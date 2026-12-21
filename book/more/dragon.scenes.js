// Scenes for the dragon area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Domains and the Eyrie Dragon. Films use the mod's own cluster-dragon GeckoLib model and its animations.
{
const W = window.WK;
const {TH, C, V3, bx, VB, island, lights, atmos, kf, ss, person, burst, showBurst, clock, beamMesh, beamBetween, rng, hn, itemModel, pickScene, lab, blk, tiledBox} = W;
const PI = Math.PI, cl = (x,a=0,b=1) => x < a ? a : x > b ? b : x, lerp = (a,b,u) => a + (b-a)*u;
const segT = (t,a,b) => cl((t-a)/(b-a));

// ---------- real blocks for the domain ----------
// An island of end stone dressed with the mod's Domain Coral, as a living domain's ground is in game.
const CORAL = ['domain_coral', 'domain_coral', 'domain_coral_fan'];
function isle(vb, cx, cy, cz, r, seed, o={}){
  const p = o.p ?? .93;
  island(vb, cx, cy, cz, r, (x,z,q,d) => {
    if (q > p && !(o.skip && o.skip(x,z,d))) vb.add(cx+x, cy+1, cz+z, o.plant || CORAL[Math.floor(hn(x,z,seed+9)*3) % 3]);
    return o.top ? o.top(x,z,q,d) : C.es; }, seed);
}
// A Chain Post: the mod's own block (scaled up a little so it reads from afar); its base sits at the group's origin.
// a patch of Domain Coral on end stone; bleach(f) turns it to Bleached Domain Coral once f passes one half
function coralPatch(){
  const g = new TH.Group(), live = new TH.Group(), dead = new TH.Group(), a = new VB(), b = new VB();
  [[0,0,0,'domain_coral'],[1,0,0,'domain_coral_fan'],[-1,0,1,'domain_coral'],[1,0,-1,'domain_coral'],[-1,0,-1,'domain_coral_fan'],[0,0,1,'domain_coral_fan']].forEach(([x,y,z,k]) => {
    a.add(x,y,z,k); b.add(x,y,z, k === 'domain_coral_fan' ? 'bleached_domain_coral_fan' : 'bleached_domain_coral'); });
  a.build(live); b.build(dead); g.add(live, dead); dead.visible = false;
  g.userData.bleach = f => { dead.visible = f > .5; live.visible = !dead.visible; };
  return g;
}
function chainPost(){ const g = new TH.Group(); blk(g, 'chain_post', 0, .75, 0, {s:1.5}); g.userData.anim = () => {}; return g; }

// ---------- the real dragon: GeckoLib bones posed from its animation keyframes ----------
function sample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
// A dragon in a group that faces +z (point it with g.lookAt). size 1 = the mod's size (18 blocks of wing).
function dragon(parent, size=1){
  const g = new TH.Group(); parent.add(g);
  const inner = new TH.Group(); inner.rotation.y = PI; g.add(inner);
  const root = new TH.Group(); root.scale.setScalar(size/16); inner.add(root);
  const fb = W.dragonModel(); fb.scale.setScalar(size*1.1); fb.position.y = size*3; g.add(fb);
  const R = {g, root, M:null, A:{}, size, last:[['fly',0]]};
  const rad = TH.MathUtils.degToRad;
  R.pose = (...ls) => {
    R.last = ls;
    if (!R.M){ fb.userData.anim(ls[0][1]); return; }
    const {bones, rest} = R.M;
    for (const n in bones){ const b = bones[n], r = rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.set(1,1,1); }
    for (const [name, t, w=1] of ls){
      const a = R.A[name]; if (!a || w <= 0) continue;
      const tm = a.loop === 'loop' ? ((t % a.len) + a.len) % a.len : cl(t, 0, a.len);
      for (const b of a.bones){
        const o = bones[b.n]; if (!o) continue;
        if (b.ch.rotation){ const v = sample(b.ch.rotation, tm); o.rotation.x += rad(v[0])*w; o.rotation.y += rad(v[1])*w; o.rotation.z += rad(v[2])*w; }
        if (b.ch.position){ const v = sample(b.ch.position, tm); o.position.x += v[0]*w; o.position.y += v[1]*w; o.position.z += v[2]*w; }
        if (b.ch.scale){ const v = sample(b.ch.scale, tm); o.scale.set(lerp(o.scale.x, Math.max(v[0],1e-4), w), lerp(o.scale.y, Math.max(v[1],1e-4), w), lerp(o.scale.z, Math.max(v[2],1e-4), w)); }
      }
    }
  };
  // a timeline of [start, anim] entries, cross-faded over .35 s
  R.seq = (t, list) => {
    let i = 0; while (i+1 < list.length && list[i+1][0] <= t) i++;
    const cur = list[i], prev = list[i-1], w = prev ? cl((t - cur[0])/.35) : 1;
    if (prev && w < 1) R.pose([cur[1], t - cur[0] + (cur[2]||0), w], [prev[1], t - prev[0] + (prev[2]||0), 1-w]);
    else R.pose([cur[1], t - cur[0] + (cur[2]||0)]);
    return cur[1];
  };
  R.head = v => { g.updateMatrixWorld(true); if (R.M) return R.M.bones.jaw.getWorldPosition(v); return v.copy(g.position).add(V3(0, size*3, size*5).applyQuaternion(g.quaternion)); };
  R.at = (p, look, roll=0) => { g.position.copy(p); if (look) g.lookAt(look); if (roll) g.rotateZ(roll); };
  R.fade = a => { g.visible = a > .01; if (!R.M) return; root.traverse(o => { if (o.material){ o.material.transparent = a < 1; o.material.opacity = a; } }); };
  W.mobLoad('cluster-dragon', D => { if (!D) return; R.M = W.mobBuild(D, 'cluster-dragon', root); D.anims.forEach(a => R.A[a.n] = a); fb.visible = false; R.pose(...R.last); });
  return R;
}
// flies along f(t) (a point), facing where it goes; returns the turn rate (rad/s, + = right) for banking
function along(R, f, t, roll=true){
  const p = f(t), q = f(t + .05), r = f(t + .1);
  const h1 = Math.atan2(q.x - p.x, q.z - p.z), h2 = Math.atan2(r.x - q.x, r.z - q.z);
  let d = h2 - h1; while (d > PI) d -= 2*PI; while (d < -PI) d += 2*PI;
  const turn = -d/.05;
  R.at(p, q, roll ? cl(turn*.25, -.6, .6) : 0);
  return turn;
}

// ---------- shared pieces ----------
function own(g){ g.traverse(o => { if (o.material){ o.material = o.material.clone(); o.material.userData.base = o.material.color.clone(); o.material.userData.op0 = o.material.opacity; } }); return g; }
function tint(g, col, f){ const c = new TH.Color(col); g.traverse(o => { if (o.material && o.material.userData.base) o.material.color.copy(o.material.userData.base).lerp(c, f); }); }
function fadeG(g, a){ g.visible = a > .01; g.traverse(o => { if (o.material && o.material.userData.op0 !== undefined){ o.material.transparent = true; o.material.opacity = o.material.userData.op0*a; o.material.depthWrite = a > .98; } }); }
function starTex(){
  const c = document.createElement('canvas'); c.width = c.height = 32; const x = c.getContext('2d'), r = rng(3);
  x.fillStyle = '#0a0614'; x.fillRect(0,0,32,32);
  for (let i=0;i<60;i++){ x.fillStyle = ['#2fd0b0','#c58cff','#ffffff','#7b4fd0'][i%4]; x.fillRect((r()*32)|0, (r()*32)|0, 1, 1); }
  const t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter; t.wrapS = t.wrapT = TH.RepeatWrapping; return t;
}
// the Eyrie: island, the nest hill with its hollow and the flush bedrock socket, pillars scattered round it with crystals.
// There is no portal bowl (no exit portal since 1.0.0): portal is an empty stand-in so older scenes keep working.
function eyrie(g, o={}){
  const vb = new VB(), R = o.R ?? 16, ring = o.ring ?? 11, n = o.n ?? 10, r = rng((o.seed ?? 5) + 300);
  isle(vb, 0, 0, 0, R, o.seed ?? 5, {p:.95, top:o.top, plant:o.plant, skip:(x,z,d) => d < 5.8});
  for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ const d = Math.hypot(x,z); if (d > 5.3) continue; const h = d <= 3.2 ? 4 : Math.max(1, Math.round(4 - (d-3.2)*1.6 + (hn(x,z,o.seed ?? 5) > .7 ? 1 : 0))); for (let y=1;y<=h;y++) vb.add(x,y,z, y===h && d>3.2 ? (hn(x,z,7) > .6 ? 'void_slate' : hn(x,z,8) > .5 ? 'worn_end_stone' : C.es) : y > h - 2 && hn(x,y,z) > .7 ? 'cobbled_void_slate' : C.es); }
  // the hollow: a scorched floor at y 4, one block of bedrock in it, flush; a broken lip of raw rock and leaning slate fangs
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const d = Math.hypot(x,z);
    if (d <= 2.2) vb.add(x,4,z, !x && !z ? 'bedrock' : hn(x,z,11) > .7 ? 'crusted_end_stone' : 'scorched_end_stone');
    else if (d <= 3.2 && hn(x,z,o.seed ?? 5) > .3 && !(z < 0 && Math.abs(x) <= 1)) vb.add(x,5,z, hn(x,z,3) > .5 ? 'worn_end_stone' : 'void_slate'); }
  [[3,1],[-3,1],[1,3],[-2,-2]].forEach(([x,z],i) => { for (let y=5;y<=6+(i%2);y++) vb.add(x,y,z, i === 3 ? (y === 6 ? 'crying_obsidian' : C.obs) : (y + i) % 3 ? 'void_slate' : 'cobbled_void_slate'); });
  // shed scales drift into piles in the hollow's corners
  [[2,-1],[-1,2]].forEach(([x,z]) => vb.add(x,5,z,'scale_pile'));
  vb.build(g);
  const portal = new TH.Group(); portal.visible = false; g.add(portal);
  const pillars = [], gap = .7; // the arc toward the Spire (north) is kept open
  for (let i=0;i<n;i++){
    const a = -PI/2 + gap/2 + (i + .5)/n*(PI*2 - gap) + (r() - .5)*.25;
    const far = R > 0 ? Math.max(ring, Math.min(ring*2.4, R - 1.5)) : ring, d = ring + Math.pow(r(), 1.6)*(far - ring);
    const x = Math.cos(a)*d, z = Math.sin(a)*d, h = (o.h0 ?? 6) + (i%3)*2;
    bx(g, x, h/2 + .5, z, 1.6, h, 1.6, C.obs); blk(g, 'bedrock', x, h + .9, z, {s:.8});
    const cry = bx(g, x, h + 1.8, z, .8, .8, .8, '#ff7ad9', {glow:1}), cage = bx(g, x, h + 1.8, z, 1.2, 1.2, 1.2, '#ffd0f4', {op:.25, glow:1});
    pillars.push({top:V3(x, h + 1.8, z), cry, cage, on:true});
  }
  const set = (p, on) => { p.on = on; p.cry.visible = p.cage.visible = on; };
  return {portal, pillars, set, post:V3(0,4.5,0), tick(T){ pillars.forEach((p,i) => { p.cry.rotation.set(T+i, T*1.3, 0); p.cage.rotation.set(-T, T*.7+i, 0); }); }};
}
// a flat layer of breath cloud sharing one material, so its opacity can follow the storm
function layer(g, R, n, seed, col='#c9a3e0', op=.16, inner=0){
  const lg = new TH.Group(), r = rng(seed), mat = new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false});
  for (let i=0;i<n;i++){ const a = r()*PI*2, d = inner + Math.sqrt(r())*(R-inner); const m = new TH.Mesh(W.BG, mat); m.position.set(Math.cos(a)*d, (r()-.5)*1.2, Math.sin(a)*d); m.scale.set(3+r()*5, .6+r()*.7, 3+r()*5); m.userData.v = (r()-.5)*.5; lg.add(m); }
  g.add(lg); return {g:lg, mat, op0:op, drift(dt){ lg.children.forEach(m => { m.position.x += m.userData.v*dt; if (Math.hypot(m.position.x, m.position.z) > R) m.position.x *= -.98; }); }};
}
// the storm deck: cells drifting from the rim to the centre at an even speed in a spiral, thinning to nothing at the centre (no clear eye), now and then a flash inside one
function deck(g, o){
  const R = o.R, n = o.n || 90, r = rng(o.seed || 9), cells = [];
  for (let i=0;i<n;i++){
    const c = new TH.Group(), mat = new TH.MeshLambertMaterial({color:'#7d6494', transparent:true, opacity:.6, depthWrite:false, emissive:new TH.Color('#140818')});
    for (let k=0;k<3;k++){ const m = new TH.Mesh(W.BG, mat); m.position.set((r()-.5)*3, (r()-.2)*1.4, (r()-.5)*3); m.scale.set(2.5+r()*2.5, 1.2+r()*1.4, 2.5+r()*2.5); c.add(m); }
    c.userData = {u0:r(), a0:r()*PI*2, mat, k:r(), fl:0};
    g.add(c); cells.push(c);
  }
  let acc = 0;
  return {cells, update(T, dt, str, cyc=20){
    acc += dt; const flash = acc > .5; if (flash) acc = 0;
    cells.forEach((c,i) => {
      const d = c.userData, u = (d.u0 + T/cyc) % 1, rr = R * Math.pow(1-u, o.curve ?? 1), a = d.a0 + (o.spiral ?? .35)*(R - rr)/R*2.2;
      c.position.set(Math.cos(a)*rr, o.y + Math.sin(T*.3 + i)*.3, Math.sin(a)*rr);
      const rim = cl((R - rr)/(o.rimFade ?? R*.18)), eye = cl((rr - (o.eye ?? 0))/(o.eyeFade ?? R*.3));
      const on = d.k < str ? 1 : 0, op = rim*eye*on*(.4 + .35*str);
      d.mat.opacity = op; c.visible = op > .02;
      if (flash && c.visible && Math.random() < (o.flash ?? .05)*str*2) d.fl = .35;
      d.fl = Math.max(0, d.fl - dt); d.mat.emissive.set(d.fl > 0 ? '#c8a0ff' : '#140818');
    });
  }};
}
// a glider with elytra that fold
function flier(col='#3d7fd0'){
  const g = new TH.Group();
  bx(g,0,0,0,.5,.34,1.5,col); bx(g,0,.05,.95,.44,.44,.44,'#c9a27a'); bx(g,0,.2,1.0,.46,.14,.46,'#4a3020'); bx(g,0,-.02,-.95,.42,.22,.55,'#3a3358');
  const ws = [-1,1].map(sx => { const w = new TH.Group(); w.position.set(sx*.25,.18,.35); bx(w,sx*.8,0,-.55,1.6,.05,1.2,'#8a8fa0'); g.add(w); return w; });
  g.userData.fold = f => ws.forEach((w,i) => { const sx = i ? 1 : -1; w.rotation.z = sx*(.12 + f*1.25); w.rotation.y = -sx*f*.5; });
  g.userData.fold(0);
  return g;
}
// a chain of links between two points
function chain(g, n=14){
  const m = Math.max(2, Math.round(n/2)), ls = Array.from({length:m}, (_,i) => { const q = new TH.Group(), c = blk(q, 'chain', 0, 0, 0); c.rotation.set(PI/2, i%2 ? PI/2 : 0, 0); q.userData.c = c; g.add(q); return q; });
  return {set(a, b, on=true, k=1){ const len = a.distanceTo(b)/m;
    ls.forEach((l,i) => { const u = (i + .5)/m*k; l.visible = on && (i + 1)/m <= k + 1e-6; l.position.lerpVectors(a, b, u); l.lookAt(b); l.userData.c.scale.set(1.6, len*1.02, 1.6); }); }};
}
// a lightning bolt from the sky to a point
function bolt(g, col='#f2e6ff'){
  const lg = new TH.BufferGeometry(); lg.setAttribute('position', new TH.Float32BufferAttribute(new Array(30).fill(0),3));
  const l = new TH.Line(lg, new TH.LineBasicMaterial({color:col})); l.visible = false; g.add(l);
  const glow = bx(g,0,0,0,1.6,1.6,1.6,'#d8c0ff',{glow:1, op:.5, add:1}); glow.visible = false;
  return {strike(p, top=40){ const a = lg.attributes.position.array; for (let i=0;i<10;i++){ const j = i && i < 9 ? 1 : 0; a[i*3] = p.x + (Math.random()-.5)*2.4*j; a[i*3+1] = top - i*(top - p.y)/9; a[i*3+2] = p.z + (Math.random()-.5)*2.4*j; } lg.attributes.position.needsUpdate = true; glow.position.copy(p); },
    show(on){ l.visible = glow.visible = on; }};
}
// breath puffs that can be placed and faded one by one
function puffs(g, n, col='#d78fcf', op=.42, sz=1.4, kind='dragon_breath'){
  const ks = window.BLK.particles[kind] || window.BLK.particles.dragon_breath, tint = new TH.Color(col).lerp(new TH.Color('#ffffff'), .45);
  return Array.from({length:n}, (_,j) => {
    const p = new TH.Group(), r = rng(j + 17), mat = new TH.SpriteMaterial({map:W.btex(ks[j % ks.length]), color:tint, transparent:true, opacity:op, depthWrite:false});
    for (let i=0;i<7;i++){ const sp = new TH.Sprite(mat); sp.position.set((r()-.5)*.9, (r()-.5)*.5, (r()-.5)*.9); sp.scale.setScalar(.3 + r()*.35); p.add(sp); }
    p.material = mat; p.userData.op = op; p.scale.setScalar(sz); p.visible = false; g.add(p); return p; });
}
// experience orbs: the game's own orb, drawn from its sprite
const orbs = (g, n) => Array.from({length:n}, () => { const m = itemModel('xp-orb', .022); m.visible = false; g.add(m); return m; });
function ring(g, r, col, y=0, op=.7, seg=64){
  const pts = []; for (let i=0;i<=seg;i++){ const a = i/seg*PI*2; pts.push(V3(Math.cos(a)*r, y, Math.sin(a)*r)); }
  const l = new TH.Line(new TH.BufferGeometry().setFromPoints(pts), new TH.LineBasicMaterial({color:col, transparent:true, opacity:op})); g.add(l); return l;
}
function disc(g, r, col, op=.18){ const m = new TH.Mesh(new TH.CircleGeometry(r, 48), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide})); m.rotation.x = -PI/2; g.add(m); return m; }
function moonTex(){
  const c = document.createElement('canvas'); c.width = c.height = 32; const x = c.getContext('2d'), t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter;
  let last = -1;
  return {t, draw(ph){ const k8 = Math.round(ph*8) % 8; if (k8 === last) return; last = k8; const th = k8/8*PI*2, k = Math.cos(th);
    x.clearRect(0,0,32,32);
    for (let i=0;i<32;i++) for (let j=0;j<32;j++){ const X = (i-15.5)/14, Y = (j-15.5)/14; if (X*X+Y*Y > 1) continue; const s = Math.sqrt(1-Y*Y);
      const lit = th <= PI ? X <= k*s : X >= -k*s; x.fillStyle = lit ? (hn(i,j,2) > .8 ? '#cfcab0' : '#ece8d2') : '#2a2440'; x.fillRect(i,j,1,1); }
    t.needsUpdate = true; }};
}
// the mod's Dragon Heart block, with a faint glow round it
function heartBlock(g){ const h = new TH.Group(); blk(h, 'dragon_heart', 0, 0, 0, {s:.8}); bx(h,0,0,0,1.1,1.1,1.1,'#efa6e8',{glow:1, op:.25}); g.add(h); return h; }
// the dragon egg (vanilla's block), its base at the group's origin
function eggBlock(g){ const e = new TH.Group(); blk(e, 'dragon_egg', 0, .5, 0); g.add(e); return e; }
// an Eyrie Rift Gate half: the mod's block on a purpur plinth; pane = the lit core, shown when the link is open
function gate(g){ const q = new TH.Group(); blk(q, 'purpur_pillar', 0, 0, 0); blk(q, 'rift_gate', 0, 1.1, 0, {s:1.2}); const pane = bx(q,0,1.1,0,.62,.62,1.24,'#b77dff',{glow:1}); g.add(q); return {g:q, pane}; }
// an End City tower of purpur, one tiled block layer per storey; decay swaps a storey to Crumbled Purpur
const cityTower = (g, x, z, h) => { const t = new TH.Group(); t.position.set(x,0,z); const bs = []; for (let y=0;y<h;y++){ bs.push(bx(t,0,y+.5,0,2.4,1,2.4, y%3===2 ? 'purpur_pillar' : 'purpur_block')); } bx(t,0,h+.2,0,3,.4,3,'purpur_slab'); g.add(t); return {t, bs}; };

// ---------- domains: the breath tide ----------
W.SC.dragon_tide = () => {
  const s = new TH.Scene(); lights(s,.75,.8); atmos(s,{R:40, y0:-4, h:30, seed:61, top:'#1c0f30', bot:'#05030a'});
  const vb = new VB(), sats = [];
  for (let i=0;i<6;i++){ const a = i/6*PI*2 + .4, x = Math.round(Math.cos(a)*28), z = Math.round(Math.sin(a)*28); isle(vb, x, -1 + (i%2), z, 4, 70+i); sats.push(V3(x, i%2, z)); }
  vb.build(s);
  const E = eyrie(s, {R:12, ring:8, n:6, h0:4, seed:62});
  const Y = y => (y - 120)/3;   // block height to scene height
  const L0 = layer(s, 40, 150, 7, '#c9a3e0', .2);
  // a height ruler at the edge
  const rx = 36, rz = -6; bx(s, rx, Y(160)/2, rz, .2, Y(180), .2, '#e8e2c8', {glow:1, op:.5});
  for (const y of [144,160,176]) bx(s, rx, Y(y), rz, 1.4, .12, .12, '#e8e2c8', {glow:1});
  const mk = bx(s, rx, 0, rz, 1.9, .25, .25, '#ff9ae6', {glow:1});
  const fl = flier(); s.add(fl);
  const D = dragon(s, .42);
  const mt = moonTex(), moon = new TH.Sprite(new TH.SpriteMaterial({map:mt.t, fog:false})); moon.scale.set(14,14,1); moon.position.set(-70, 60, -90); s.add(moon);
  const names = ['full moon','waning gibbous','last quarter','waning crescent','new moon','waxing crescent','first quarter','waxing gibbous'];
  const L = [{hud:true, t:''},{t:'', p:V3()},{t:'Y 176 · full moon', p:V3(rx, Y(176)+.6, rz)},{t:'Y 160 · mean', p:V3(rx, Y(160)+.6, rz)},{t:'Y 144 · new moon', p:V3(rx, Y(144)+.6, rz)},{t:'Breath layer', p:V3()}];
  const dur = 24;
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur, steps:[
      [0,'Full moon. The breath layer stands at its highest: Y 176 by default, the mean of 160 plus a tide of 16.'],
      [4,'The tide follows the moon through Minecraft’s eight-day cycle. Each night the layer sinks a little.'],
      [10.5,'New moon: the layer is down at Y 144, and the storm deck over it is at a quarter of its strength.'],
      [14,'The glider has held Y 170 all along. Tonight it is above the cloud, where no Chain Post can ground it.'],
      [18,'Then the moon waxes and the layer climbs back. By full moon the same height is under the cloud again.']],
      cam(t){ const a = .5 + t*.035; return {p:V3(Math.cos(a)*62, 20, Math.sin(a)*62), t:V3(4, 9, 0)}; }},
    update(T, dt, L_, v){
      const t = this.ft, day = t/dur*8, ph = (day/8) % 1, lv = .5 + .5*Math.cos(ph*PI*2), y = 160 + 16*Math.cos(ph*PI*2), str = .25 + .75*lv;
      mt.draw(ph); E.tick(T);
      if (v){ const c = v.cam.position, h = Math.hypot(c.x, c.z) || 1; moon.position.set(-c.x/h*110, 52, -c.z/h*110); }
      L0.g.position.y = Y(y); L0.mat.opacity = .08 + .2*str; L0.drift(dt);
      mk.position.y = Y(y);
      const a = T*.22; fl.position.set(Math.cos(a)*22, Y(170), Math.sin(a)*22); fl.lookAt(Math.cos(a+.1)*22, Y(170), Math.sin(a+.1)*22);
      const b = T*.3; along(D, u => V3(Math.cos(-u*.3)*10, 11 + Math.sin(u)*.6, Math.sin(-u*.3)*10), T); D.pose(['soar', T]);
      const under = y > 170;
      L[0].t = `Day ${Math.min(8, Math.floor(day)+1)} · ${names[Math.floor(day) % 8]} · layer at Y ${Math.round(y)} · storm ${Math.round(str*100)}%`;
      L[1].t = under ? 'Glider at Y 170: under the cloud, posts can ground it' : 'Glider at Y 170: above the cloud, free'; L[1].p.copy(fl.position).add(V3(0,1.4,0));
      L[5].p.set(-30, Y(y)+1, 18);
    }};
};

// ---------- domains: a Chain Post grounds a glider ----------
W.SC.dragon_ground = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:40, y0:-4, h:28, seed:63});
  const vb = new VB(); isle(vb,0,0,0,15,64,{p:.94, skip:(x,z,d) => d < 2.5}); isle(vb,30,-2,-6,7,65); vb.build(s);
  const post = chainPost(); post.position.y = .5; s.add(post);
  const rg = ring(s, 13, '#c58cff', .6, .8), rd = disc(s, 13, '#c58cff', .08); rd.position.y = .58;
  const L0 = layer(s, 46, 110, 11, '#c9a3e0', .17); L0.g.position.y = 17;
  const A = flier(), B = flier('#d0603d'), Cf = flier('#3dd07a'); s.add(A, B, Cf);
  const ch = chain(s, 18), pl = person('#d0b03d'); s.add(pl);
  const br = burst(s, '#c58cff'), br2 = burst(s, '#ff9ae6'), b3 = burst(s,'#ffffff');
  const asc = itemModel('potion-ascent', .06); s.add(asc);
  const trail = puffs(s, 12, '#ffffff', .5, .4, 'cloud');
  const L = [{hud:true, t:''},{t:'', p:V3(), hide:true},{t:'Chain Post · reach 48 blocks', p:V3(0,4.4,0)},{t:'Breath layer', p:V3(-30,18.5,10)},{t:'', p:V3(), hide:true}];
  const pA = kf([[0,-38,10,8],[3,-13,10,4],[5,-3,10,1],[5.5,-1,9,1],[6.2,1.5,1.6,1.5],[9,1.5,1.6,1.5]], 0); // unused, kept for shape
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:32, steps:[
      [0,'A glider comes in under the breath layer, inside an active domain.'],
      [2.6,'It enters a Chain Post’s reach: 48 blocks across the ground from the post, at any height under the cloud.'],
      [3.2,'Short bursts are allowed. The clock runs for 40 ticks, two seconds, of fall-flying in reach.'],
      [5.2,'Then the chains lash out, the dragon roars, the elytra fold and the glider is dragged down, about 24 blocks a second for up to 5 seconds.'],
      [7.2,'It lands with no fall damage. Grounded. Logging out mid-drag doesn’t help: the drag resumes on return.'],
      [10,'Above the cloud there is no grounding at all.'],
      [14.5,'Posts are blocks. Clear them and the sky over that ground is free to fly in.'],
      [20.5,'With no post in reach, a glider crosses under the cloud untouched, until the post is replanted.'],
      [25,'The fast way up is a Potion of Ascent: it launches you 40 blocks above the cloud.']],
      cam(t){
        if (t < 9.5) return {p:kf([[0,-30,16,30],[4,-14,14,24],[7,-4,9,18],[9.5,2,8,16]],t), t:kf([[0,-20,9,6],[4,-6,8,2],[7,0,4,1],[9.5,0,3,0]],t)};
        if (t < 14) return {p:kf([[9.5,-10,30,34],[14,10,30,34]],t), t:V3(0,16,0)};
        if (t < 25) return {p:kf([[14,10,8,16],[19.5,8,8,14],[20.6,-2,14,36],[25,-6,12,30]],t), t:kf([[14,0,2,0],[19.5,0,2,0],[20.6,0,7,0],[25,0,6,0]],t)};
        return {p:kf([[25,-8,10,26],[32,4,36,34]],t), t:kf([[25,0,4,0],[28,0,16,0],[32,4,24,0]],t)};
      }},
    update(T, dt){
      const t = this.ft, broken = t > 17.2, tm = t - 2.6;
      post.userData.anim(T); post.visible = !broken; post.scale.set(1, t > 16 ? Math.max(.05, 1 - (t-16)/1.2) : 1, 1);
      rg.visible = rd.visible = !broken; const act = t > 2.6 && t < 7.2; rg.material.opacity = act ? .6 + Math.sin(T*10)*.3 : .5; rd.material.opacity = act ? .16 : .07;
      L0.drift(dt);
      // glider A: in, held, dragged, grounded
      const drag = segT(t, 5.2, 6.4);
      let pa;
      if (t < 5.2){ const u = segT(t, 0, 5.2); pa = V3(lerp(-40, 0, u), 10, lerp(9, 2, u)); }
      else pa = V3(0, lerp(10, 1.6, ss(drag)), 2);
      A.position.copy(pa); A.lookAt(pa.x + 2, pa.y, pa.z - .2); A.userData.fold(drag); A.rotation.x += drag > 0 && drag < 1 ? .6 : 0; A.visible = t < 10;
      ch.set(V3(0,2.6,0), pa, t > 5.2 && t < 7.4, cl((t-5.2)/.25));
      showBurst(br, V3(0,1.6,2), (t-6.4)/.8);
      // glider B over the top
      const ub = segT(t, 9.5, 14); B.visible = t > 9.5 && t < 14.2; B.position.set(lerp(-40, 40, ub), 22, lerp(6, -4, ub)); B.lookAt(B.position.x + 2, 22, B.position.z - .25);
      // the player breaks the post
      const wp = kf([[0,8,.5,9],[13.6,8,.5,9],[15.6,1.6,.5,1.2],[25,1.6,.5,1.2],[25.5,4,.5,4]], t);
      pl.position.copy(wp); pl.userData.walk(T, t > 13.6 && t < 15.6); pl.rotation.y = t < 15.6 ? Math.atan2(-6.4, -7.8) : -2.4;
      pl.children[5].rotation.x = t > 15.8 && t < 17.2 ? Math.sin(T*16)*.8 : 0;
      showBurst(br2, V3(0,2,0), (t-17.2)/.8);
      // glider C under the cloud, free
      const uc = segT(t, 20.5, 25); Cf.visible = t > 20.5 && t < 25.2; Cf.position.set(lerp(-40, 40, uc), 9, lerp(-2, 4, uc)); Cf.lookAt(Cf.position.x + 2, 9, Cf.position.z + .15);
      // the player drinks Ascent and is launched above the cloud
      const ua = segT(t, 26, 28.6); asc.visible = t > 25 && t < 26.2; asc.position.copy(wp).add(V3(.4, 1.9, .3)); asc.rotation.y = T*2;
      if (t > 26){ pl.position.y = lerp(.5, 28, ss(ua)); pl.userData.walk(T, false); }
      showBurst(b3, V3(wp.x, 17, wp.z), (t-27.4)/.7);
      trail.forEach((p,i) => { const k = i/11; p.visible = t > 26 && t < 30; p.position.set(wp.x + Math.sin(i*2.3)*.3, lerp(.5, pl.position.y, 1 - k*.8), wp.z + Math.cos(i*1.7)*.3); p.material.opacity = .5*(1-k); });
      const timer = cl(tm/2)*40;
      L[0].t = t < 2.6 ? 'Fall-flying, out of reach' : t < 5.2 ? `In reach under the cloud: ${Math.round(timer)} / 40 ticks` : t < 7.2 ? 'Grounded · dragged down, no fall damage' : t < 10 ? 'Grounded' : t < 14.5 ? 'Above the cloud: free' : t < 17.2 ? 'Mining the Chain Post' : t < 25 ? 'No post in reach: free' : 'Potion of Ascent';
      L[1].hide = !(t > 5.2 && t < 9.5) && !(t > 9.5 && t < 14) && !(t > 20.5 && t < 25);
      L[1].t = t < 9.5 ? (t < 7.2 ? 'Grounded! The dragon roars' : 'Safe on the ground') : t < 14 ? 'Above the cloud: no grounding' : 'Under the cloud, no post: free';
      L[1].p.copy(t < 9.5 ? A.position : t < 14 ? B.position : Cf.position).add(V3(0,1.4,0));
      L[2].hide = broken; L[4].hide = t < 27.2 || t > 32; L[4].t = 'Launched 40 blocks above the cloud'; L[4].p.copy(pl.position).add(V3(0,2.6,0));
    }};
};

// ---------- domains: the dome from outside ----------
W.SC.dragon_dome = () => {
  const s = new TH.Scene(); lights(s,.72,.8); atmos(s,{R:90, y0:-6, h:40, seed:66, n:300});
  s.fog = new TH.Fog('#120a20', 90, 260);
  const Rd = 44, yl = 18, curve = 12;
  const vb = new VB(), r = rng(67);
  for (let i=0;i<9;i++){ const a = i/9*PI*2 + r()*.3, d = 20 + r()*18, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); isle(vb, x, -1 + (i%3), z, 3 + r()*2, 80+i, {p:.9}); }
  for (let i=0;i<10;i++){ const a = r()*PI*2, d = 58 + r()*40, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); island(vb, x, Math.round(-4 + r()*6), z, 2 + r()*4, (xx,zz,q) => q > .6 ? 'worn_end_stone' : C.es, 90+i); }
  vb.build(s);
  const E = eyrie(s, {R:11, ring:7, n:6, h0:4, seed:68});
  for (let i=0;i<6;i++){ const p = chainPost(); const a = i*1.1 + .5, d = 14 + i*3; p.position.set(Math.cos(a)*d, .5, Math.sin(a)*d); s.add(p); }
  const L0 = layer(s, Rd - 1, 140, 12, '#c9a3e0', .14); L0.g.position.y = yl;
  const dk = deck(s, {R:Rd - 2, y:yl + 4, n:80, seed:13});
  // the dome: a wall that fades in from the ground, rising to the layer, curving inward over it
  const c = document.createElement('canvas'); c.width = 64; c.height = 128; const x = c.getContext('2d');
  for (let i=0;i<64;i++) for (let j=0;j<128;j++){ const v = j/127, a = Math.min(1, (1-v)*2.2) * (.55 + .45*Math.sin(i*.9 + Math.sin(j*.15)*2)); x.fillStyle = `rgba(190,150,255,${a.toFixed(3)})`; x.fillRect(i,j,1,1); }
  const tex = new TH.CanvasTexture(c); tex.wrapS = TH.RepeatWrapping; tex.repeat.set(10,1);
  const pts = [V3(Rd,0,0), V3(Rd,yl*.5,0), V3(Rd,yl,0)]; for (let k=1;k<=8;k++){ const a = k/8*PI/2; pts.push(V3(Rd - curve + Math.cos(a)*curve, yl + Math.sin(a)*curve, 0)); }
  const dm = new TH.MeshBasicMaterial({map:tex, transparent:true, opacity:.6, side:TH.DoubleSide, depthWrite:false, blending:TH.AdditiveBlending});
  const dome = new TH.Mesh(new TH.LatheGeometry(pts.map(p => new TH.Vector2(p.x, p.y)), 96), dm); s.add(dome);
  const fl = flier(); s.add(fl);
  const D = dragon(s, .38);
  const L = [{hud:true, t:''},{t:'The dome', p:V3(Rd*.7, 10, Rd*.7)},{t:'Breath layer', p:V3(-10, yl+1, -20)},{t:'Storm deck', p:V3(12, yl+7, -8)},{t:'The Wastes', p:V3(-60, 4, 50)},{t:'', p:V3(), hide:true}];
  const path = t => kf([[0,-95,10,30],[9,-Rd+2,10,22],[13,-12,12,10],[17,24,12,-24],[21,Rd+18,13,-40],[26,Rd+40,13,-56]], t);
  return {scene:s, labels:L, cam:{fov:50},
    film:{dur:28, steps:[
      [0,'From the Wastes a living domain shows as a dome: a faint, shimmering wall around its edge.'],
      [4,'The wall rises from the ground, fading in over its first 48 blocks, up to the breath layer, then curves 48 blocks in over it.'],
      [9,'Cross it and you are inside. From in here the wall is drawn at 40% of its outside strength.'],
      [13,'Above: the breath layer and the storm deck drifting to the Eyrie. Below: Chain Posts that ground fliers under the cloud.'],
      [19,'Cross back out and the advancement fires: The Air Clears.'],
      [23,'A dead domain has no dome, no layer and no storm. They go the moment its dragon dies.']],
      cam(t){ const p = path(t), q = path(t + .4), d = q.clone().sub(p).setY(0).normalize(), k = ss(segT(t, 17.5, 20));
        const pa = p.clone().add(d.clone().multiplyScalar(-14)).add(V3(0,7,0)).add(V3(-d.z,0,d.x).multiplyScalar(5)), ta = p.clone().add(d.clone().multiplyScalar(10)).add(V3(0,3,0));
        const pb = p.clone().add(d.clone().multiplyScalar(18)).add(V3(0,12,0)), tb = p.clone().add(d.clone().multiplyScalar(-30)).add(V3(0,6,0));
        return {p:pa.lerp(pb, k), t:ta.lerp(tb, k)}; }},
    update(T, dt, L_, v){
      const t = this.ft, dead = segT(t, 23.5, 25.5), alive = 1 - dead;
      E.tick(T); L0.drift(dt); dk.update(T, dt, alive, 24);
      L0.mat.opacity = .14*alive; L0.g.visible = alive > .01;
      tex.offset.x = T*.01;
      const inside = v && Math.hypot(v.cam.position.x, v.cam.position.z) < Rd;
      dm.opacity = .6*(inside ? .4 : 1)*alive; dome.visible = alive > .01;
      const p = path(t); fl.position.copy(p); fl.lookAt(path(t + .4)); fl.userData.fold(0);
      D.g.visible = alive > .5; along(D, u => V3(Math.cos(u*.35)*9, 11, Math.sin(u*.35)*9), T); D.pose(['soar', T]);
      L[0].t = t < 9 ? 'Outside the domain' : t < 19 ? 'Inside an active domain' : t < 23.5 ? 'Outside again' : 'The dragon is dead: no dome';
      L[5].hide = !(t > 19 && t < 24.5); L[5].t = 'Advancement made! The Air Clears'; L[5].p.copy(p).add(V3(0,2.2,0));
      L[1].hide = L[2].hide = L[3].hide = alive < .5;
    }};
};

// ---------- domains: the storm deck ----------
W.SC.dragon_deck = () => {
  const s = new TH.Scene(); lights(s,.7,.8); atmos(s,{R:60, y0:-4, h:30, seed:71});
  const R = 46, base = new TH.Group(); s.add(base);
  const vb = new VB(), r = rng(72);
  for (let i=0;i<10;i++){ const a = i/10*PI*2 + r()*.4, d = 18 + r()*22; isle(vb, Math.round(Math.cos(a)*d), -1 + (i%2), Math.round(Math.sin(a)*d), 3 + r()*2.5, 100+i, {p:.9}); }
  vb.build(base);
  const E = eyrie(base, {R:11, ring:7, n:8, h0:4, seed:73});
  ring(base, R, '#c58cff', 18, .35);
  const dk = deck(s, {R, y:20, n:110, eyeFade:R*.3, seed:21, flash:.05});
  // the far wall: the storm past where its cells are drawn, heaped higher toward the heart, seen from the rim or outside
  const wallG = new TH.Group(); s.add(wallG); { const wr = rng(23), wm = new TH.MeshLambertMaterial({color:'#6d557f', transparent:true, opacity:.85, depthWrite:false, emissive:new TH.Color('#140818')});
    for (let i=0;i<90;i++){ const a = wr()*PI*2, d = R*(.2 + .75*Math.sqrt(wr())), h = 3 + (1 - d/R)*14*wr(); const m = new TH.Mesh(W.BG, wm); m.position.set(Math.cos(a)*d, 21 + h/2, Math.sin(a)*d); m.scale.set(6 + wr()*6, h, 6 + wr()*6); wallG.add(m); } }
  wallG.visible = false;
  const st = puffs(s, 40, '#b77dff', .5, 2.2);
  const D = dragon(s, .4);
  const rs = rng(5), spots = Array.from({length:40}, () => { const a = rs()*PI*2, d = Math.sqrt(rs())*9; return V3(Math.cos(a)*d, 4 + rs()*5, Math.sin(a)*d); });
  const fogY = new TH.Fog('#5a3478', 12, 75), fogO = new TH.Fog('#5a3478', 4, 38);
  const mk = (str, msg, cyc) => (t,T,L,dt) => {
    s.fog = null; E.tick(T); dk.update(T, dt, str, cyc); st.forEach(p => p.visible = false); wallG.visible = false;
    D.g.visible = true; along(D, u => V3(Math.cos(u*.3)*10, 12, Math.sin(u*.3)*10), T); D.pose(['soar', T]);
    lab(L,0,msg,0,0,0); L[0].hud = true;
    lab(L,1,'Thinning over the Eyrie: no clear eye',0,22,0); lab(L,2,'Cells drift in from the rim',R*.8,22,R*.3); lab(L,3,'Domain edge',-R*.72,19,-R*.72);
  };
  const collapse = (n, fog, msg) => (t,T,L,dt) => {
    E.tick(T); dk.update(T, dt, 0, 20); D.g.visible = false; wallG.visible = false;
    const k = (T % 12)/12;
    st.forEach((p,i) => { p.visible = i < n; const q = spots[i]; p.position.set(q.x, lerp(24, q.y, ss(cl(k*3 - i*.02))), q.z); p.material.opacity = .45; });
    s.fog = fog > 30 ? fogY : fogO;
    lab(L,0,msg,0,0,0); lab(L,1,`${n} bottleable clouds settle round the perch`,0,14,0); L[2].hide = L[3].hide = true;
  };
  const defs = {
    full:{name:'Full moon storm', cam:{t:V3(0,10,0), d:110, el:.55}, build(){}, upd:mk(1, 'Full moon · the storm at full strength · a flash every so often', 20)},
    new:{name:'New moon calm', cam:{t:V3(0,10,0), d:110, el:.55}, build(){}, upd:mk(.25, 'New moon · deckCalm 0.25: a quarter of the storm', 20)},
    eye:{name:'Under the centre', cam:{t:V3(0,22,0), d:20, el:-.28}, build(){}, upd:mk(1, 'From the perch: the storm thins overhead but leaves no hole', 20)},
    wall:{name:'The far wall', cam:{t:V3(0,22,0), d:120, el:.08}, build(){}, upd(t,T,L,dt){ mk(1, 'From outside: the storm heaped toward the heart, a wall on the horizon', 20)(t,T,L,dt); wallG.visible = true; dk.cells.forEach(c => c.visible = false); L[1].hide = true; }},
    young:{name:'Kill: a young domain', cam:{t:V3(0,6,0), d:34, el:.3}, build(){}, upd:collapse(12, 48, 'Breath storm of a young domain · 12 clouds · fog to 48 blocks')},
    old:{name:'Kill: an old domain', cam:{t:V3(0,6,0), d:30, el:.3}, build(){}, upd:collapse(40, 18, 'Breath storm of a 28-day domain · 40 clouds · fog to 16 blocks')}
  };
  const S = pickScene(s, defs, 'full', 4); S.labels[0].hud = true; return S;
};

// ---------- domains: breath clouds settling ----------
W.SC.dragon_clouds = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:30, y0:-2, h:20, seed:74});
  const vb = new VB(); isle(vb,0,0,0,14,75,{p:.93, skip:(x,z,d) => d < 9}); vb.build(s);
  for (const [x,z] of [[-10,4],[7,-9],[10,7],[-6,-10]]) W.chorusPlant(s, x, .5, z, .35);
  const pl = person(); s.add(pl);
  const cap = ring(s, 8, '#ffd27a', .6, .6);
  const ps = puffs(s, 18, '#a04fd0', .55, 1.8);
  const bot = itemModel('breath', .06); s.add(bot);
  const st = ps.map(() => ({on:false, age:0, p:V3()}));
  let acc = 0, bottles = 0;
  const run = (o) => (t,T,L,dt) => {
    const per = o.per, life = 4;   // one in-game interval per second of film; a cloud hangs 1,200 ticks = 4 intervals
    acc += dt;
    const pp = o.walk ? V3(Math.cos(T*.4)*6, .5, Math.sin(T*.4)*6) : V3(0,.5,0);
    pl.position.copy(pp); pl.userData.walk(T, !!o.walk); pl.rotation.y = o.walk ? -T*.4 : T*.1;
    cap.position.set(pp.x, 0, pp.z);
    while (acc > 1/per){ acc -= 1/per;
      const near = st.filter(c => c.on && c.p.distanceTo(pp) < 8).length;
      if (near < o.cap && Math.random() < o.chance){ const c = st.find(c => !c.on); if (c){ const a = Math.random()*PI*2, d = 1 + Math.random()*6; c.on = true; c.age = 0; c.p.set(pp.x + Math.cos(a)*d, 1.6 + Math.random()*1.4, pp.z + Math.sin(a)*d); } } }
    st.forEach((c,i) => { const m = ps[i]; if (c.on){ c.age += dt; if (c.age > life) c.on = false;
        if (o.walk && c.on && c.p.distanceTo(pp.clone().setY(c.p.y)) < 1.6){ c.on = false; bottles++; } }
      m.visible = c.on; if (c.on){ m.position.copy(c.p); m.position.y += Math.sin(T + i)*.15; m.material.opacity = .55*Math.min(1, c.age*2, (life - c.age)*1.5); m.rotation.y = T*.2 + i; } });
    bot.visible = !!o.walk; bot.position.copy(pp).add(V3(.5,2.2,.2)); bot.rotation.y = T*2;
    const near = st.filter(c => c.on).length;
    lab(L,0,o.msg,0,0,0); L[0].hud = true;
    lab(L,1, o.walk ? `Bottles filled: ${bottles}` : `Clouds hanging: ${near} · cap ${o.cap} within 32 blocks`, pp.x, 3.6, pp.z);
    lab(L,2,'32 blocks', pp.x + 8, 1, pp.z);
  };
  const defs = {
    edge:{name:'Domain edge', cam:{t:V3(0,2,0), d:44, el:.62}, build(){}, upd:run({per:1, chance:.4, cap:4, msg:'Domain edge · a 40% chance every 15 s · cap 4 · each hangs a minute'})},
    eyrie:{name:'Near the Eyrie', cam:{t:V3(0,2,0), d:44, el:.62}, build(){}, upd:run({per:1, chance:.6, cap:4, msg:'At the Eyrie · 1.5× the chance: 60% every 15 s'})},
    roost:{name:'In the Roost', cam:{t:V3(0,2,0), d:44, el:.62}, build(){}, upd:run({per:4, chance:.6, cap:16, msg:'The Roost · 4× as often, 4× as many: thick enough to bottle by walking'})},
    bottle:{name:'Bottling', cam:{t:V3(0,2,0), d:38, el:.55}, build(){}, upd:run({per:4, chance:.6, cap:16, walk:1, msg:'A glass bottle fills from a cloud as from the dragon’s own breath'})}
  };
  const S = pickScene(s, defs, 'edge', 3); S.labels[0].hud = true; return S;
};

// ---------- domains: Endermen and the stare ----------
W.SC.dragon_stare = () => {
  const s = new TH.Scene(); lights(s,.72,.85); atmos(s,{R:24, y0:-2, h:18, seed:76});
  const vb = new VB(); island(vb,0,0,0,11,(x,z,q) => q > .95 ? C.chorus : C.es,77); vb.build(s);
  W.chorusPlant(s,-6,.5,-4,.7); W.chorusPlant(s,5,.5,-7,.6);
  const en = own(W.endermanModel('#120e18','#c58cff')); en.scale.setScalar(.55); s.add(en);
  const eyes = []; en.traverse(o => { if (o.material && o.material.color.getHexString() === 'c58cff') eyes.push(o); });
  const pl = person(); s.add(pl);
  const hd = new TH.Group(); bx(hd,0,0,0,.62,.6,.7,'#1a1320'); bx(hd,0,.05,.42,.5,.34,.3,'#2c2036'); for (const sx of [-1,1]){ bx(hd,sx*.16,.18,.42,.1,.06,.02,'#e07cf5',{glow:1}); bx(hd,sx*.18,.42,-.05,.08,.24,.08,'#cfc9b0'); } pl.add(hd); hd.position.y = 1.78;
  const mbg = bx(s,0,0,0,1.6,.18,.08,'#2a2238'), mfg = bx(s,0,0,0,1.6,.18,.1,'#ff6b6b',{glow:1});
  const lg = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineDashedMaterial({color:'#ffd27a', dashSize:.3, gapSize:.2})); s.add(lg);
  const tp = burst(s,'#b77dff'), tp2 = burst(s,'#b77dff');
  const L = [{hud:true, t:''},{t:'', p:V3()},{t:'', p:V3(), hide:true}];
  // stare on/off through the film: [from, to]
  const looks = [[2,4],[6,6.9],[7.05,9.4],[17,22]];
  const staring = t => looks.some(([a,b]) => t >= a && t < b);
  const meter = t => { // ticks of unbroken stare as of t (a slip of up to 4 ticks is forgiven)
    let m = 0, last = 0; for (let x = 0; x <= t; x += .05){ if (staring(x)){ m += .05; last = x; } else if (x - last > .2) m = 0; } return m; };
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:28, steps:[
      [0,'Endermen everywhere work on a threshold now. A glance doesn’t set one off.'],
      [2,'Hold its eyes and a clock runs: 60 ticks, three seconds, of sustained eye contact.'],
      [4,'Look away before then and the clock resets. Nothing happens.'],
      [6.9,'A slip of up to 4 ticks off its eyes still counts as unbroken, so a twitch of the mouse won’t save you.'],
      [9.4,'Three seconds: it takes offence, screams and comes for you, as in vanilla.'],
      [13,'Wear a dragon head, or hold one in the offhand, and they treat you as invisible.'],
      [17,'Stare all you like: the clock never starts.'],
      [23,'One already angry at you still freezes and dodges under a look at once, as in vanilla. And none of them ever picks a fight with the dragon.']],
      cam(t){ return {p:kf([[0,-5,5,13],[9,-4,5,12],[11,1,5,12],[13,-5,5,13],[28,-3,6,14]],t), t:kf([[0,.5,2.2,0],[9,1,2.2,0],[11,-1,1.8,0],[13,0,2.2,0],[28,0,2.2,0]],t)}; }},
    update(T){
      const t = this.ft, m = meter(t), ang = t > 9.4 && t < 13, head = t > 13;
      const ep = t < 9.8 ? V3(3,.5,0) : t < 13 ? V3(-1.6,.5,.8) : V3(lerp(3, -3, segT(t, 14, 26)), .5, lerp(0, -2.4, segT(t,14,26)));
      en.position.copy(ep); en.userData.anim(T*(ang ? 3 : 1)); en.position.x += ang ? Math.sin(T*40)*.04 : 0;
      en.rotation.y = Math.atan2(-2.5 - ep.x, 0 - ep.z) * (ang || t < 13 ? 1 : 0) + (t >= 13 ? Math.PI/2 + Math.sin(T*.5)*.3 : 0);
      eyes.forEach(e => e.material.color.set(ang ? '#ff4040' : '#c58cff'));
      showBurst(tp, V3(3,2,0), (t-9.6)/.6); showBurst(tp2, V3(-1.6,2,.8), (t-9.8)/.6);
      pl.position.set(-2.5,.5,0); pl.userData.walk(T, false);
      const look = staring(t); pl.rotation.y = look ? Math.atan2(ep.x + 2.5, ep.z) : 2.6 + Math.sin(T)*.2;
      hd.visible = head; pl.children[3].visible = pl.children[4].visible = !head;
      const k = head ? 0 : cl(m/3);
      mbg.position.copy(ep).add(V3(0,3.6,0)); mfg.scale.x = Math.max(.001, k*1.6); mfg.position.copy(mbg.position).add(V3(-.8 + k*.8, 0, .02)); mbg.visible = mfg.visible = t < 9.4 || head;
      const a = lg.geometry.attributes.position.array, e0 = V3(-2.5,2.3,0), e1 = ep.clone().add(V3(0,2.7,0));
      a.set([e0.x,e0.y,e0.z,e1.x,e1.y,e1.z]); lg.geometry.attributes.position.needsUpdate = true; lg.computeLineDistances(); lg.visible = look;
      L[0].t = head ? 'Dragon head worn · Endermen ignore you' : ang ? 'It took offence' : `Eye contact: ${Math.round(Math.min(3, m)*20)} / 60 ticks`;
      L[1].t = head ? 'Hidden: no clock' : look ? 'Staring' : 'Looking away'; L[1].p.copy(ep).add(V3(0,4.3,0));
      L[2].hide = !head; L[2].t = 'Dragon head'; L[2].p.set(-2.5, 2.7, 0);
    }};
};

// ---------- domains: the Roost and its storm ----------
W.SC.dragon_roost = () => {
  const s = new TH.Scene(); lights(s,.68,.75); atmos(s,{R:26, y0:0, h:24, seed:78, col:'#ff9ae6', top:'#2a1240'});
  const E = eyrie(s, {R:17, ring:12, n:10, h0:6, seed:79, top:(x,z,q) => q > .8 && q <= .86 ? 'breath_moss' : C.es});
  const D = dragon(s, .5);
  const b1 = bolt(s), b2 = bolt(s), pf = puffs(s, 26, '#d78fcf', .3, 2), ob = orbs(s, 12), sc = itemModel('dragon-scale', .06); s.add(sc);
  const brk = burst(s, '#ff7ad9');
  const rp = rng(4); pf.forEach(p => { const a = rp()*PI*2, d = 3 + rp()*12; p.position.set(Math.cos(a)*d, 3 + rp()*7, Math.sin(a)*d); p.visible = true; p.userData.v = (rp()-.5)*.6; });
  let alive = 10, next = 1, flash = 0, orbT = 0, oi = 0, scT = 6, scaleAt = -10, scp = V3();
  const L = [{hud:true, t:''},{t:'The perch', p:V3(0,9.5,0)},{t:'Strike!', p:V3(), hide:true},{t:'XP falls from the dragon', p:V3(), hide:true},{t:'A Dragon Scale, once a perch cycle', p:V3(), hide:true}];
  const interval = () => Math.round(100 + 500*alive/10);
  return {scene:s, labels:L, cam:{target:V3(0,9,0), dist:74, el:.28, az:.7, min:20, max:140},
    act(a){ if (a === 'crystal'){ const p = E.pillars.filter(p => p.on); if (p.length){ const q = p[(Math.random()*p.length)|0]; E.set(q, false); showBurst(brk, q.top, .01); brk.userData.t = 0; brk.userData.p = q.top.clone(); alive--; next = Math.min(next, .3); } }
      if (a === 'crown'){ E.pillars.forEach(p => E.set(p, true)); alive = 10; } },
    update(T, dt){
      E.tick(T);
      const p0 = u => V3(Math.cos(u*.32)*15, 15 + Math.sin(u*.5)*1.5, Math.sin(u*.32)*15);
      along(D, p0, T); D.pose(['soar', T]);
      if (brk.userData.p){ brk.userData.t += dt; showBurst(brk, brk.userData.p, brk.userData.t/.7); }
      next -= dt; flash -= dt;
      if (next <= 0){ const iv = interval()/200; next = iv/2 + Math.random()*iv; const tg = Math.random() < .2 ? V3(0,8,0) : E.pillars[(Math.random()*10)|0].top.clone().add(V3(0,-1,0)); b1.strike(tg, 40); b2.strike(tg, 40); flash = .16; L[2].p.copy(tg).add(V3(0,2,0)); }
      b1.show(flash > 0); b2.show(flash > .08); L[2].hide = flash < -.6;
      pf.forEach(p => { p.position.x += p.userData.v*dt; if (Math.abs(p.position.x) > 14) p.userData.v *= -1; });
      orbT -= dt; if (orbT <= 0){ orbT = 1.25; const m = ob[oi++ % ob.length]; m.visible = true; m.position.copy(D.g.position); m.userData.v = V3((Math.random()-.5)*2, 0, (Math.random()-.5)*2); }
      ob.forEach(m => { if (!m.visible) return; m.userData.v.y -= 9.8*dt; m.position.addScaledVector(m.userData.v, dt); m.rotation.y += dt*3; if (m.position.y < .6){ m.position.y = .6; m.userData.v.set(0,0,0); } });
      L[3].hide = false; L[3].p.copy(ob[(oi+ob.length-1) % ob.length].position).add(V3(0,.8,0));
      scT -= dt; if (scT <= 0){ scT = 14; scaleAt = T; D.g.getWorldPosition(scp); }
      const k = T - scaleAt; sc.visible = k < 12; sc.position.set(scp.x*(1 - cl(k/1.5)*.3), lerp(scp.y, 1, cl(k/1.5)), scp.z*(1 - cl(k/1.5)*.3)); sc.rotation.y = T;
      L[4].hide = k > 8; L[4].p.copy(sc.position).add(V3(0,1,0));
      const iv = interval();
      L[0].t = `${alive}/10 crystals · a storm strike every ${(iv/20).toFixed(0)} s on average (${iv} ticks)`;
    }};
};

// ---------- domains: Chain Posts come back ----------
W.SC.dragon_posts = () => {
  const s = new TH.Scene(); lights(s,.78,.8); atmos(s,{R:50, y0:-4, h:20, seed:81});
  const N = 18, cs = 2, r = rng(82), vb = new VB(), cells = [];
  for (let i=0;i<N;i++) for (let j=0;j<N;j++){
    const x = (i - N/2 + .5)*cs, z = (j - N/2 + .5)*cs, d = Math.hypot(i, j)/(N*1.41);   // the Eyrie at the corner (0,0)
    const land = hn(i, j, 3) > .18;
    if (land) for (let a=0;a<cs;a++) for (let b=0;b<cs;b++){ vb.add(x - .5 + a, 0, z - .5 + b, hn(i*2+a, j*2+b, 5) > .93 ? 'worn_end_stone' : C.es); if (hn(i*2+a, j*2+b, 9) > .94) vb.add(x - .5 + a, 1, z - .5 + b, CORAL[(i+j+a) % 3]); }
    const ch = lerp(.5, .03, Math.sqrt(d*1.2));
    if (land && hn(i, j, 7) < ch) cells.push({i, j, p:V3(x, .5, z), d});
  }
  vb.build(s);
  const g0 = new TH.Group(); s.add(g0);
  const E = eyrie(g0, {R:6, ring:4, n:4, h0:2, seed:83}); g0.position.set(-N/2*cs - 6, -1, -N/2*cs - 6); g0.scale.setScalar(.8);
  cells.forEach((c,k) => { c.post = chainPost(); c.post.scale.setScalar(.8); c.post.position.copy(c.p); s.add(c.post); c.disc = disc(s, 6, '#9b4fd0', .12); c.disc.position.set(c.p.x, .56 + k*.002, c.p.z); c.box = new TH.LineSegments(new TH.EdgesGeometry(new TH.BoxGeometry(cs*.96, .1, cs*.96)), new TH.LineBasicMaterial({color:'#ffd27a', transparent:true, opacity:0})); c.box.position.set(c.p.x, .6, c.p.z); s.add(c.box); });
  // the player clears a patch near the middle; the domain's timer brings one back; the dragon brings another
  const mid = V3(4, .5, 6), cut = cells.filter(c => c.p.distanceTo(mid) < 9).sort((a,b) => a.p.x - b.p.x);
  const back1 = cut[1] || cut[0], back2 = cut[cut.length-2] || cut[0];
  const pl = person(); s.add(pl);
  const D = dragon(s, .5);
  const bs = cut.map(() => burst(s,'#ff9ae6')), bb1 = burst(s,'#c58cff'), bb2 = burst(s,'#c58cff');
  const L = [{hud:true, t:''},{t:'The Eyrie', p:V3(-N/2*cs - 6, 6, -N/2*cs - 6)},{t:'Posts thin out toward the edge: 25% of chunks → 6%', p:V3(N/2*cs - 6, 3, N/2*cs - 2)},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true}];
  const tb = i => 6 + i*1.1;
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:36, steps:[
      [0,'Posts are generated per chunk: a 25% chance at the Eyrie falling to 6% at the domain’s edge. Each grounds a circle 48 blocks across the ground.'],
      [5,'Mine the posts and their circles go. Clear an area and it is free to fly in.'],
      [14,'Every 6,000 ticks (5 minutes) the domain looks around each player in it: one chunk within 6 chunks that has lost its post gets it back.'],
      [19,'The dragon replants in person: flying over a chunk that lost its post, within 32 blocks, it sets one back, at most once every 2,400 ticks.'],
      [26,'Which chunks hold a post never changes. Replanting restores the domain; it never fills it in.'],
      [31,'After a kill there is no replanting: posts in a dead domain go inert and crumble as players come near.']],
      cam(t){ return {p:kf([[0,30,36,34],[5,20,24,26],[14,20,26,30],[19,14,40,44],[26,28,36,32],[36,30,38,36]],t), t:kf([[0,-6,0,-6],[5,4,0,6],[19,4,0,4],[26,-4,0,-4],[36,-4,0,-4]],t)}; }},
    update(T){
      const t = this.ft, dead = t > 31;
      E.tick(T);
      cells.forEach(c => { let on = true; const k = cut.indexOf(c);
        if (k >= 0 && t > tb(k)) on = false;
        if (c === back1 && t > 15.5) on = true;
        if (c === back2 && t > 22.2) on = true;
        const cr = dead ? segT(t, 31.5 + c.d*3, 32.5 + c.d*3) : 0;
        c.post.visible = on && cr < 1; c.post.scale.set(.8, .8*(1-cr), .8); c.post.userData.anim(T);
        c.disc.visible = on && !dead; c.box.material.opacity = t > 26 && t < 31 ? .7 : 0;
      });
      cut.forEach((c,k) => showBurst(bs[k], c.p.clone().add(V3(0,1,0)), (t - tb(k))/.6));
      showBurst(bb1, back1.p.clone().add(V3(0,1,0)), (t-15.5)/.7); showBurst(bb2, back2.p.clone().add(V3(0,1,0)), (t-22.2)/.7);
      const route = cut.map(c => c.p);
      const wp = t < 5 ? V3(-6,.5,-2) : t < tb(cut.length) ? (() => { const k = Math.min(cut.length-1, Math.floor((t-5)/1.1)); return route[k].clone().add(V3(-1,0,0)); })() : V3(mid.x - 2, .5, mid.z + 6);
      pl.position.lerp(wp, .08); pl.userData.walk(T, t > 5 && t < tb(cut.length)); pl.rotation.y = 1.6;
      const fp = u => V3(lerp(-40, 40, u), 7, lerp(-16, 2*(back2.p.z/2) + back2.p.z*.5, u));
      const ud = segT(t, 19, 26); D.g.visible = t > 19 && t < 26.5;
      const path = u => back2.p.clone().add(V3(lerp(-38, 38, u), 6 + Math.sin(u*PI)*2 - (Math.abs(u - .5) < .1 ? 2.5 : 0), lerp(-10, 10, u)));
      along(D, path, ud); D.pose(Math.abs(ud - .5) < .12 ? ['replant', (ud - .38)*30] : ['fly', T]);
      L[0].t = t < 5 ? `${cells.length} Chain Posts in view` : t < 14 ? 'Clearing posts: the sky over them is free' : t < 19 ? 'The domain’s timer: one post back' : t < 26 ? 'The dragon flies over and replants' : t < 31 ? 'The fixed set of post chunks' : 'Dead domain: posts crumble';
      L[3].hide = !(t > 15.5 && t < 19); L[3].t = 'Replanted on the timer'; L[3].p.copy(back1.p).add(V3(0,3,0));
      L[4].hide = !(t > 22.2 && t < 26); L[4].t = 'Replanted by the dragon'; L[4].p.copy(back2.p).add(V3(0,3,0));
    }};
};

// ---------- the dragon: how it moves ----------
W.SC.dragon_moves = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:40, y0:-4, h:30, seed:84});
  const E = eyrie(s, {R:16, ring:11, n:10, h0:6, seed:85});
  s.userData.tick.push(T => E.tick(T));
  const defs = {
    circle:{name:'Circling (soar)', cam:{t:V3(0,11,0), d:46, el:.38}, build(g){ this.d = dragon(g, .9); },
      upd(t,T,L){ const d = defs.circle.d; along(d, u => V3(Math.cos(u*.3)*14, 16 + Math.sin(u*.6), Math.sin(u*.3)*14), T, false); d.pose(['soar', T]); lab(L,0,'Holding pattern: a slow soar that rolls by itself', d.g.position.clone().add(V3(0,4,0))); lab(L,1,'Vanilla’s 24 flight nodes, centred on its own perch',0,22,0); }},
    bank:{name:'Banking into turns', cam:{t:V3(0,14,0), d:56, el:.45}, build(g){ this.d = dragon(g, .85); this.k = 0; this.b = 0; },
      upd(t,T,L,dt){ const d = defs.bank;
        const f = u => { const a = u*.45; return V3(Math.sin(a)*20, 16, Math.sin(a)*Math.cos(a)*16); };
        const turn = along(d.d, f, T);
        const deg = turn*180/PI*.25;   // degrees of heading swing over five ticks
        const a = Math.abs(deg), side = deg > 0 ? 1 : -1;
        if (!(d.b !== 0 && d.b === side && a >= 6)) d.b = a >= 12 ? side : 0;
        d.k += (d.b - d.k)*Math.min(1, dt*4);
        const w = Math.abs(d.k), nm = d.k > 0 ? 'bank_right' : 'bank_left';
        d.d.pose([nm, T, w], ['fly', T, 1 - w]);
        lab(L,0,`Heading swing ${a.toFixed(0)}° per 5 ticks → ${d.b ? (d.b > 0 ? 'banks right' : 'banks left') : 'level'}`, d.d.g.position.clone().add(V3(0,4,0)));
        lab(L,1,'Banks in at 12°, levels out below 6°',0,24,0); }},
    beats:{name:'Three wingbeats', cam:{t:V3(0,13,0), d:52, el:.16}, build(g){ this.ds = ['fly','fly_loose','fly_lazy'].map(() => dragon(g, .62)); },
      upd(t,T,L){ ['fly','fly_loose','fly_lazy'].forEach((n,i) => { const d = defs.beats.ds[i], p = V3((i-1)*15, 13 + Math.sin(T*1.2 + i)*.5, 0); d.at(p, p.clone().add(V3(0,0,5))); d.pose([n, T + i]); lab(L,i,n.replace('_',' '),p.clone().add(V3(0,5,0))); });
        lab(L,3,'One of three, changing every half minute or so, so it never reads as one loop',0,22,0); }},
    hover:{name:'Hover and land', cam:{t:V3(0,8,0), d:32, el:.22}, build(g){ this.d = dragon(g, .7); },
      upd(t,T,L){ const d = defs.hover.d, k = T % 9;
        const y = k < 4 ? lerp(14, 5.2, ss(k/4)) : 4.6;
        d.at(V3(0, y, 0), V3(0, y, 5)); d.seq(k, [[0,'hover'],[4,'land'],[6.6,'perch_idle'],[8.6,'takeoff']]);
        lab(L,0, k < 4 ? 'Landing approach: hover' : k < 6.6 ? 'land' : k < 8.6 ? 'perch idle' : 'takeoff', 0, y + 6, 0); }},
    heal:{name:'Crystal heal', cam:{t:V3(4,12,2), d:30, el:.2}, build(g){ this.d = dragon(g, .7); this.b = beamMesh(g, '#ff9ae6', .12); this.o = orbs(g, 4); },
      upd(t,T,L){ const d = defs.heal, p = E.pillars[0].top, at = V3(p.x - 7, 13 + Math.sin(T*1.3)*.4, p.z + 4);
        d.d.at(at, V3(p.x, at.y, p.z)); d.d.pose(['hover', T], ['crystal_heal', T]);
        const v = V3(); if (d.d.M) d.d.M.bones.chest.getWorldPosition(v); else v.copy(at); beamBetween(d.b, p, v); d.b.material.opacity = .6 + Math.sin(T*8)*.25;
        lab(L,0,'While a crystal mends a wound, the heart plates open and the chest pulses', at.clone().add(V3(0,5,0))); lab(L,1,'End Crystal', p.clone().add(V3(0,1.5,0)));
        const k = (T % 2)/2; d.o.forEach((o,i) => { const a = i*1.6 + .4; o.visible = true; o.position.set(p.x + Math.cos(a)*(1 + k*2.4), lerp(p.y - 2, .9, Math.min(1, k*1.4)) + Math.sin(k*PI)*.8, p.z + Math.sin(a)*(1 + k*2.4)); });
        lab(L,2,'Each mend spills 3 XP round the pillar’s foot', V3(p.x, 1.6, p.z + 3)); }},
    shed:{name:'Shedding a scale', cam:{t:V3(0,7,0), d:26, el:.25}, build(g){ this.d = dragon(g, .7); this.sc = itemModel('dragon-scale', .05); g.add(this.sc); },
      upd(t,T,L){ const d = defs.shed, k = T % 6; d.d.at(V3(0,4.6,0), V3(-5,4.6,5)); d.d.seq(k, [[0,'perch_idle'],[2,'shed_scale'],[3.8,'perch_idle',3.8]]);
        const u = segT(k, 3, 4.2); d.sc.visible = k > 3; d.sc.position.set(lerp(1.2, 3.8, u), lerp(7, 5, u) + (u >= 1 ? Math.sin(T*2)*.1 : 0), lerp(0, 2.5, u)); d.sc.rotation.y = T*2;
        lab(L,0,'One Dragon Scale per perch cycle (5–8 minutes)', 0, 12, 0); if (k > 3) lab(L,1,'Dragon Scale', d.sc.position.clone().add(V3(0,1,0))); }}
  };
  return pickScene(s, defs, 'circle', 4);
};

// ---------- the dragon: its patrol ----------
W.SC.dragon_patrol = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:70, y0:-4, h:30, seed:86, n:300});
  const Rd = 62, Rp = 40, vb = new VB(), r = rng(87), sats = [];
  for (let i=0;i<14;i++){ const a = i/14*PI*2 + r()*.3, d = 18 + r()*38, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); isle(vb, x, -2 + (i%3), z, 3 + r()*3, 120+i, {p:.95}); sats.push(V3(x, (i%3) - 1, z)); }
  vb.build(s);
  const E = eyrie(s, {R:12, ring:8, n:8, h0:4, seed:88});
  ring(s, Rd, '#c58cff', 1, .6); ring(s, Rd - 6, '#ffd27a', 1, .35);
  const st = 0.6, wps = Array.from({length:8}, (_,i) => { const a = st + i/8*PI*2; let x = Math.cos(a)*Rp*(i === 2 ? 1.45 : 1), z = Math.sin(a)*Rp*(i === 2 ? 1.45 : 1); const d = Math.hypot(x,z); if (d > Rd - 6){ x *= (Rd-6)/d; z *= (Rd-6)/d; } return V3(x, 13, z); });
  const wm = wps.map((p,i) => { const m = bx(s, p.x, p.y, p.z, .9, .9, .9, i === 2 ? '#ffd27a' : '#5ff2d6', {glow:1}); return m; });
  // a broken post near waypoint 4
  const bp = wps[4].clone().setY(0).multiplyScalar(.98); const pv = new VB(); island(pv, Math.round(bp.x), -1, Math.round(bp.z), 5, C.es, 140); pv.build(s);
  const post = chainPost(); post.position.set(bp.x, .5, bp.z); s.add(post); const stump = blk(s, 'polished_void_slate_slab', bp.x, .75, bp.z);
  const circle = []; for (let i=0;i<6;i++){ const a = st - PI/2 + i/6*PI*2; circle.push(V3(Math.cos(a)*12, 14, Math.sin(a)*12)); }
  const pts = [...circle, ...wps, wps[0].clone().multiplyScalar(.5).setY(14), V3(Math.cos(st)*12, 14, Math.sin(st)*12).multiplyScalar(1), circle[1], circle[2]];
  const curve = new TH.CatmullRomCurve3(pts, false, 'centripetal');
  let ur = 0, best = 1e9; for (let i=0;i<=400;i++){ const p = curve.getPointAt(i/400); const d = Math.hypot(p.x - bp.x, p.z - bp.z); if (d < best){ best = d; ur = i/400; } }
  const T0 = 2, T1 = 32, at = t => curve.getPointAt(cl((t - T0)/(T1 - T0)));
  const tr = (ur*(T1 - T0)) + T0;   // film time over the broken post
  const pos = t => { if (t < T0){ const a = st - PI/2 - (T0 - t)*.4; return V3(Math.cos(a)*12, 14, Math.sin(a)*12); } if (t > T1){ const a = (t - T1)*.4 + Math.atan2(circle[2].z, circle[2].x); return V3(Math.cos(a)*12, 14, Math.sin(a)*12); } const p = at(t); if (Math.abs(t - tr) < 1.6) p.y -= Math.sin((t - tr + 1.6)/3.2*PI)*7; return p; };
  const D = dragon(s, .7);
  const tp = puffs(s, 24, '#d78fcf', .5, 2); let ti = 0, tt = 0;
  const pl = person(); pl.position.copy(sats[3]).add(V3(0,1.5,0)); s.add(pl);
  const rb = burst(s, '#c58cff');
  const L = [{hud:true, t:''},{t:'Perch', p:V3(0,9,0)},{t:'Domain edge', p:V3(-Rd*.7, 3, Rd*.7)},{t:'24 blocks inside the edge', p:V3(Rd*.66, 3, -Rd*.66)},{t:'', p:V3(), hide:true},{t:'A player in the domain', p:pl.position.clone().add(V3(0,2.5,0))}];
  let last = -1;
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:38, steps:[
      [0,'With players in its domain and nobody in its Roost, every 3 to 6 minutes the dragon flies a patrol.'],
      [2,'It plans a loop of 8 waypoints, 120 to 200 blocks out round its perch, each 28 blocks above the ground beneath it.'],
      [8,'Any waypoint past the edge is pulled in to 24 blocks inside it. The dragon never leaves its own domain.'],
      [11,'As it flies it trails breath: every 80 ticks a 35% chance of a cloud, unless three already hang close by.'],
      [tr - 2,'Over a chunk that lost its Chain Post, within 32 blocks, it dips and sets the post back in person.'],
      [tr + 3,'It banks into the turns between waypoints; a loop that hasn’t come round in 4 minutes gives up and goes home.'],
      [T1 - 1,'Home: a last leg to its outer ring, and it takes up its circle over the Eyrie again.']],
      cam(t){ const a = .3 + t*.02; if (Math.abs(t - tr) < 3.5){ const k = 1 - Math.abs(t - tr)/3.5; const far = V3(Math.cos(a)*78, 58, Math.sin(a)*78), near = bp.clone().add(V3(14,12,14)); return {p:far.lerp(near, ss(k*1.6 > 1 ? 1 : k*1.6)), t:V3(0,4,0).lerp(bp.clone().setY(4), ss(Math.min(1,k*1.6)))}; } return {p:V3(Math.cos(a)*78, 58, Math.sin(a)*78), t:V3(0,4,0)}; }},
    update(T, dt){
      const t = this.ft; E.tick(T);
      if (t < last) { tp.forEach(p => p.visible = false); ti = 0; }
      last = t;
      const turn = along(D, pos, t);
      const rep = Math.abs(t - tr) < 1.3;
      const bk = cl(-turn*.9, -1, 1);
      if (rep) D.pose(['replant', t - tr + 1.3]); else if (t < T0 || t > T1) D.pose(['soar', T]); else D.pose([bk > 0 ? 'bank_right' : 'bank_left', T, Math.abs(bk)], ['fly', T, 1 - Math.abs(bk)]);
      post.visible = t > tr; post.scale.setScalar(t > tr ? Math.min(1, (t - tr)*3) : 0); stump.visible = t <= tr; post.userData.anim(T);
      showBurst(rb, bp.clone().setY(2), (t - tr)/.7);
      wm.forEach((m,i) => { m.visible = t > 2 + i*.2; m.rotation.y = T; });
      tt += dt; if (t > T0 && t < T1 && tt > .9){ tt = 0; if (Math.random() < .6){ const p = tp[ti++ % tp.length]; p.visible = true; p.position.copy(D.g.position); p.userData.b = t; } }
      tp.forEach(p => { if (!p.visible) return; const k = (t - p.userData.b)/9; p.material.opacity = .5*(1 - k); if (k > 1 || k < 0) p.visible = false; p.scale.setScalar(1.4 + k*1.6); });
      L[0].t = t < T0 ? 'Circling its perch' : t < T1 ? `Patrol · waypoint ${Math.max(1, Math.min(8, Math.floor(cl((t - T0)/(T1 - T0))*9.2)))} of 8` : 'Back to its circle';
      L[4].hide = !(Math.abs(t - tr) < 2.5); L[4].t = t < tr ? 'A lost Chain Post' : 'Replanted'; L[4].p.copy(bp).add(V3(0,3.5,0));
    }};
};

// ---------- the dragon: the charge and the fireball ----------
W.SC.dragon_attack = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:40, y0:-2, h:26, seed:89});
  const E = eyrie(s, {R:22, ring:15, n:6, h0:6, seed:90, rot:.52});
  const D = dragon(s, .7);
  const pl = person(); s.add(pl);
  const X = new TH.Group(); for (const r of [.8, -.8]){ const m = bx(X,0,.55,0,2.4,.08,.3,'#ff6b6b',{glow:1}); m.rotation.y = r; } s.add(X);
  const fb = bx(s,0,0,0,.9,.9,.9,'#d050ff',{glow:1}), fbg = bx(s,0,0,0,1.5,1.5,1.5,'#ff9ae6',{glow:1, op:.35, add:1});
  const jaw = bx(s,0,0,0,1,1,1,'#ff9ae6',{glow:1, op:.5, add:1});
  const pool = new TH.Mesh(new TH.CylinderGeometry(3.4,3.4,.15,24), new TH.MeshBasicMaterial({color:'#b04fe0', transparent:true, opacity:.4, depthWrite:false})); s.add(pool);
  const pp = puffs(s, 14, '#d78fcf', .5, .5);
  const hit = burst(s, '#ff9ae6'), wind = burst(s, '#ffd27a');
  const L = [{hud:true, t:''},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true}];
  const perch = V3(0,4.6,0), you = V3(17,.5,0), side = V3(17,.5,5.5);
  // part one: wind-up and charge; part two: strafe and fireball
  const dPos = t => {
    if (t < 3) return perch.clone();
    if (t < 4.4) return perch.clone().add(V3(0, 4*ss(segT(t,3,4.4)), 0));
    if (t < 6.2){ const u = segT(t,4.4,6.2); return perch.clone().add(V3(0,4,0)).lerp(you.clone().add(V3(0,1.8,0)), u).add(V3(0,0,0)).lerp(you.clone().add(V3(14,6,0)), Math.max(0, u - .8)*2.5); }
    if (t < 12) return kf([[6.2,31,8,0],[8,42,16,-16],[10,4,20,-30],[12,-34,14,-4]], t);
    if (t < 19){ const u = segT(t,12,19); return V3(lerp(-34, -6, u), lerp(14, 11, u), lerp(-4, 0, u)); }
    const u = segT(t,19,24); return V3(lerp(-6, 4, u), lerp(11, 20, u), lerp(0, -22, u)); };
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:28, steps:[
      [0,'Sitting on its perch, the dragon scans. A player more than 20 blocks out is a target for a charge.'],
      [3,'Vanilla’s dragon would go at once. This one rears up off the perch first, 8 blocks, turning on you and growling: 28 ticks of wind-up.'],
      [3.4,'It marks where you stood when the wind-up began. The charge will fly there and nowhere else.'],
      [4.4,'Then it commits. As in vanilla the charge never re-aims, so the wind-up is your warning to move.'],
      [12,'Strafing, it lines up on you. Before it spits it must hold that line for 20 ticks, a whole second, breath gathering at its jaws.'],
      [15,'The first tick of each new line growls, so a fireball is never a surprise. Vanilla waits only 5 ticks.'],
      [17.4,'The fireball flies where you were and bursts into a lingering cloud of dragon’s breath. Keep moving.']],
      cam(t){ if (t < 12) return {p:kf([[0,6,12,30],[3,4,13,30],[6.2,14,12,32],[7.5,8,26,50],[11,-4,22,46],[12,-4,14,32]],t), t:kf([[0,8,4,0],[3,8,6,0],[6.2,14,4,0],[7.5,10,8,-10],[11,-6,10,-8],[12,0,8,0]],t)};
        return {p:kf([[12,-4,12,30],[17,4,10,28],[24,18,12,26]],t), t:kf([[12,0,8,0],[17,8,4,0],[24,12,3,0]],t)}; }},
    update(T){
      const t = this.ft; E.tick(T);
      const p = dPos(t);
      if (t < 4.4) D.at(p, t < 3 ? p.clone().add(V3(Math.sin(T*.8)*4, 0, 4)) : V3(you.x, p.y, you.z));
      else D.at(p, dPos(t + .05).add(t > 6.2 && t < 12 ? V3() : V3()));
      D.seq(t, [[0,'perch_idle'],[3,'charge_windup'],[4.4,'charge'],[6.2,'fly'],[12,'strafe'],[14.4,'fly',0],[17,'spit'],[17.9,'fly']]);
      // you: stand, sidestep during the wind-up; then dodge the fireball
      const yp = t < 3.6 ? you : t < 4.4 ? you.clone().lerp(side, ss(segT(t,3.6,4.4))) : t < 17.6 ? side : side.clone().add(V3(0,0,-5*ss(segT(t,17.6,18.6))));
      pl.position.copy(yp); pl.userData.walk(T, (t > 3.6 && t < 4.4) || (t > 17.6 && t < 18.6)); pl.rotation.y = -PI/2;
      X.visible = t > 3.2 && t < 9; X.position.copy(you); X.rotation.y = T;
      showBurst(wind, perch.clone().add(V3(0,4,0)), (t-3)/1.4);
      const gather = t > 16 && t < 17.4; const hv = D.head(V3());
      jaw.visible = gather; jaw.position.copy(hv); jaw.scale.setScalar(.4 + segT(t,16,17.4)*1.2);
      const fu = segT(t, 17.4, 18.6), from = V3(-7,11,0), to = side.clone().add(V3(0,.6,0));
      fb.visible = fbg.visible = t > 17.4 && t < 18.6; fb.position.lerpVectors(from, to, fu); fbg.position.copy(fb.position); fb.rotation.set(T*4, T*3, 0);
      showBurst(hit, to, (t - 18.6)/.8);
      pool.visible = t > 18.6; pool.position.copy(side).setY(.6); pool.material.opacity = .4*(1 - segT(t, 24, 28));
      pp.forEach((m,i) => { m.visible = t > 18.6; const a = i*2.4 + T*.3, d = (i%5)*.6; m.position.set(side.x + Math.cos(a)*d, .9 + ((T*.5 + i*.13) % 1)*1.6, side.z + Math.sin(a)*d); });
      L[0].t = t < 3 ? 'Perched, scanning' : t < 4.4 ? `Wind-up: ${Math.round(segT(t,3,4.4)*28)} / 28 ticks` : t < 12 ? 'The charge: straight at the mark' : t < 16 ? 'Strafing: lining up' : t < 17.4 ? `Holding the line: ${Math.round(segT(t,16,17.4)*20)} / 20 ticks` : 'Fireball';
      L[1].hide = !(t > 3 && t < 4.6) && !(t > 15 && t < 16.4); L[1].t = 'Grrr…'; L[1].p.copy(p).add(V3(0,5,0));
      L[2].hide = !(t > 3.2 && t < 9) && !(t > 18.6); L[2].t = t < 9 ? 'Where you stood' : 'A lingering breath cloud'; L[2].p.copy(t < 9 ? you : side).add(V3(0,2.4,0));
    }};
};

// ---------- the dragon: perch cycle, rest and waking ----------
W.SC.dragon_rest = () => {
  const s = new TH.Scene(); lights(s,.7,.8); atmos(s,{R:36, y0:-2, h:24, seed:91, top:'#1a0e2e'});
  const E = eyrie(s, {R:22, ring:12, n:10, h0:6, seed:92});
  const wr = ring(s, 3.6, '#ffd27a', 5.3, .7);
  const D = dragon(s, .5);
  const pl = person(); s.add(pl);
  const sc = itemModel('dragon-scale', .05); s.add(sc);
  const zz = [0,1,2].map(() => bx(s,0,0,0,.4,.4,.08,'#e8e2ff',{glow:1, op:.8}));
  const perch = V3(0,4.6,0);
  const seq = [[0,'soar'],[5,'hover'],[8,'land'],[10.6,'perch_idle'],[12,'shed_scale'],[13.8,'perch_idle',1.8],[19,'lie_down'],[23.2,'rest_curled'],[31,'wake_up'],[34.4,'roar'],[36.4,'takeoff'],[38.6,'fly']];
  const dp = t => { if (t < 5){ const a = t*.35; return V3(Math.cos(a)*14, 15, Math.sin(a)*14); } if (t < 8){ const a = 5*.35, u = ss(segT(t,5,8)); return V3(Math.cos(a)*14, 15, Math.sin(a)*14).lerp(perch.clone().add(V3(0,3,0)), u); } if (t < 10.6) return perch.clone().add(V3(0, 3*(1 - ss(segT(t,8,10.6))), 0)); if (t < 36.4) return perch.clone(); const u = segT(t, 36.4, 42); return perch.clone().add(V3(u*10, ss(u)*16, u*6)); };
  const L = [{hud:true, t:''},{t:'', p:V3(), hide:true},{t:'Within 7 blocks of the socket: a trespass', p:V3(3, 6.4, 3), hide:true},{t:'', p:V3(), hide:true}];
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:42, steps:[
      [0,'Left alone, it is calm. Now and then it gets up and flies a circle over its Roost for half a minute to a minute.'],
      [5,'Then a slow hover in, the landing approach, and it settles in the hollow on top of its nest hill.'],
      [12,'Every 5 to 8 minutes the Roost sheds a Dragon Scale, unless 16 already lie loose there.'],
      [14,'A calm dragon sits for three to six minutes between flights. A player walking up to the nest does not stir it.'],
      [19,'It lies down…'],
      [23.2,'…and rests curled, head under a wing, breathing slow. A Dragon Storm gets it up at once; a Hush keeps it asleep.'],
      [28,'Step into the hollow, within 7 blocks of its bedrock socket, and that is a trespass. So is a hit, or a broken crystal.'],
      [31,'It wakes where it lies: 3.4 seconds of uncurling, still sitting, so you see it coming.'],
      [34.4,'Then it roars, takes off and fights. A minute with no new provocation and it is calm again.']],
      cam(t){ return {p:kf([[0,10,22,34],[8,9,14,26],[12,4,12,9],[14,12,18,32],[19,4,12,9],[27,6,13,10],[31,4,12,9],[36,8,13,22],[42,12,22,34]],t), t:kf([[0,0,10,0],[8,0,7,0],[12,1,6,1],[14,4,3,6],[19,0,6,0],[29,4,3,6],[31,0,6,0],[42,6,14,4]],t)}; }},
    update(T){
      const t = this.ft; E.tick(T);
      const p = dp(t); if (t < 5) D.at(p, dp(t + .05)); else if (t < 36.4) D.at(p, p.clone().add(V3(-1,0,3))); else D.at(p, dp(t + .05));
      const cur = D.seq(t, seq);
      const u = segT(t, 13, 14.2); sc.visible = t > 13 && t < 41; sc.position.set(lerp(1, 3.4, u), lerp(7, 5, u) + (u >= 1 ? Math.sin(T*2)*.08 : 0), lerp(0, 2.4, u)); sc.rotation.y = T*1.5;
      const pp = kf([[0,16,.5,16],[14,16,.5,16],[18,7.5,.5,7.5],[27.5,7.5,.5,7.5],[29,4.6,2.5,4.6],[30.4,2.2,4.5,2.4],[42,2.2,4.5,2.4]], t); pl.position.copy(pp); pl.userData.walk(T, (t > 14 && t < 18) || (t > 27.5 && t < 30.4)); pl.rotation.y = Math.atan2(-pp.x, -pp.z);
      zz.forEach((z,i) => { const k = (T*.5 + i/3) % 1; z.visible = t > 23.2 && t < 31; z.position.set(1 + k*2, 8 + k*3, 1 + k*.5); z.material.opacity = .8*(1-k); z.scale.setScalar(.6 + k); });
      L[0].t = t < 5 ? 'Calm · flying a circle' : t < 12 ? 'Calm · landing in the nest' : t < 14 ? 'Calm · a scale is shed' : t < 23.2 ? 'Calm · sitting 3 to 6 minutes' : t < 29.6 ? 'Calm · resting · a player close by' : t < 31 ? 'Provoked: a trespass' : t < 34.4 ? 'Waking' : 'Fighting · calm again a minute after the last provocation';
      L[2].hide = !(t > 27 && t < 33); wr.visible = t > 27 && t < 33;
      L[1].hide = !(cur === 'rest_curled' || cur === 'roar' || cur === 'shed_scale'); L[1].t = cur === 'roar' ? 'ROAR' : cur === 'shed_scale' ? 'Shedding a scale' : 'Resting curled'; L[1].p.copy(perch).add(V3(0,8,0));
      L[3].hide = !(t > 13.6 && t < 19); L[3].t = 'Dragon Scale'; L[3].p.copy(sc.position).add(V3(0,1,0));
    }};
};

// ---------- the dragon: the kill ----------
W.SC.dragon_kill = () => {
  const s = new TH.Scene(); lights(s,.72,.85); atmos(s,{R:70, y0:-4, h:30, seed:93, n:300});
  const vb = new VB(), sats = [];
  for (let i=0;i<7;i++){ const a = i/7*PI*2 + .2, x = Math.round(Math.cos(a)*48), z = Math.round(Math.sin(a)*48); isle(vb, x, -1, z, 4.5, 150+i, {skip:(xx,zz,d) => d < 2}); sats.push(V3(x, 0, z)); }
  vb.build(s);
  const E = eyrie(s, {R:16, ring:11, n:10, h0:6, seed:94});
  const D = dragon(s, .55);
  // the Eyrie Spire beside the nest: a slate root, a gap, the upper tower floating on its keel, the vault in its pod
  const spire = new TH.Group(); spire.position.set(-4, 0, -15); s.add(spire);
  bx(spire,0,4,0,4,8,4,'void_slate_bricks'); bx(spire,0,8.4,0,3.2,.8,3.2,'polished_void_slate'); bx(spire,0,13,0,3.6,6,3.6,'purpur_block'); bx(spire,0,10.2,0,2.4,.6,2.4,'cobbled_void_slate'); bx(spire,0,17.2,0,1.4,2.4,1.4,'purpur_pillar');
  bx(spire,2.6,12,0,1.6,1.6,1.6,'cobbled_void_slate'); blk(spire,'eyrie_vault',2.6,12,.9,{s:.9}); const vlt = bx(spire,2.6,12,1.37,.5,.5,.04,'#d9a8ff',{glow:1, op:.8});
  const gates = sats.map(p => { const q = gate(s); q.g.position.copy(p); q.g.lookAt(0, p.y, 0); const c = chain(s, 10), c2 = chain(s, 10); return Object.assign(q, {c, c2, b:burst(s,'#b77dff'), beam:beamMesh(s,'#c58cff',.15)}); });
  const items = [['dragon-heart',.07],['dragon-head',.07],['wing',.06],['wing',.06],['dragon-scale',.05],['dragon-scale',.05],['dragon-scale',.05],['dragon-scale',.05],['dragon-scale',.05],['dragon-scale',.05]].map(([n,sz]) => { const m = itemModel(n, sz); m.visible = false; s.add(m); return m; });
  const egg = eggBlock(s); egg.position.set(0, 7.6, 0); egg.scale.setScalar(.9);
  const xs = orbs(s, 30);
  const sp = puffs(s, 22, '#b77dff', .45, 2.2), rs = rng(8);
  const spots = sp.map(() => { const a = rs()*PI*2, d = 3 + rs()*9; return V3(Math.cos(a)*d, 4 + rs()*4, Math.sin(a)*d); });
  const db = burst(s, '#ffe7ff'), kfog = new TH.Fog('#2a1640', 6, 200);
  const L = [{hud:true, t:''},{t:'', p:V3(), hide:true},{t:'Rewards land by the perch', p:V3(0,9,4), hide:true},{t:'Eyrie Rift Gate links', p:V3(), hide:true},{t:'Dragon egg: a cluster’s first kill only', p:V3(0,9.6,0), hide:true},{t:'No exit portal: home is the Spire’s, always lit', p:V3(-4,20,-15), hide:true}];
  const rim = i => { const a = i/items.length*PI*2; return V3(Math.cos(a)*2.9, 5.9, Math.sin(a)*2.9); };
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:36, steps:[
      [0,'The last hit. The dragon’s death runs ten seconds over its perch, and its roar carries 512 blocks, not the whole End.'],
      [10,'It is gone. Everything it gives lands by the perch, round the hollow with its bedrock socket.'],
      [11,'Its Heart, its Head, two Wing Membranes, four to eight Dragon Scales, and the XP: 12,000 for a cluster’s first kill, 500 after. Each extra fighter, up to four in all, adds half the XP again and one more scale.'],
      [14,'On a cluster’s first kill only, the dragon egg.'],
      [16,'No exit portal opens. The way home is the 3×3 portal in the Spire’s forecourt, lit all along.'],
      [18,'The Roost’s air collapses into a breath storm: bottleable clouds and a violet fog that hangs five minutes.'],
      [23,'And across the cluster every Eyrie Rift Gate link snaps its chains, one after another, 10 ticks apart.'],
      [31,'In the Spire’s floating pod the Eyrie Vault unseals: a Dragon Scale opens it, once per player.']],
      cam(t){ if (t < 10) return {p:kf([[0,18,16,26],[10,16,18,28]],t), t:V3(0, 15 + t*.4, 0)};
        if (t < 23) return {p:kf([[10,10,12,14],[16,8,10,12],[23,14,16,20]],t), t:kf([[10,0,6,0],[16,0,5,0],[23,0,6,0]],t)};
        return {p:kf([[23,30,40,60],[31,50,54,50],[36,14,12,18]],t), t:kf([[23,0,2,0],[31,0,0,0],[36,0,4,0]],t)}; }},
    update(T){
      const t = this.ft; E.tick(T);
      D.g.visible = t < 10.3; D.at(V3(0, 16 + Math.min(t, 10)*.4, 0), V3(0, 16, 5)); D.pose(['death', t]);
      D.g.rotation.y += t*.05;
      showBurst(db, V3(0,18,0), (t - 9.8)/1.2);
      items.forEach((m,i) => { const t0 = 10.6 + i*.18, u = segT(t, t0, t0 + .9), p = rim(i); m.visible = t > t0; m.position.set(p.x*u, lerp(18, p.y, ss(u)) + Math.sin(u*PI)*3 + (u >= 1 ? Math.sin(T*2 + i)*.1 : 0), p.z*u); m.rotation.y = T + i; });
      xs.forEach((o,i) => { const t0 = 11 + i*.08, u = segT(t, t0, t0 + 1.4), a = i*2.4; o.visible = t > t0 && t < 22; o.position.set(Math.cos(a)*(1 + u*5), 18*(1-u) + 5 + Math.sin(u*PI)*4, Math.sin(a)*(1 + u*5)); });
      egg.visible = t > 14; egg.position.y = 7.6 + (1 - segT(t, 14, 14.8))*6;
      vlt.visible = t > 31;
      const sk = segT(t, 18, 21);
      sp.forEach((p,i) => { p.visible = t > 18; const q = spots[i]; p.position.set(q.x, lerp(26, q.y, ss(cl(sk*1.4 - i*.02))), q.z); p.material.opacity = .45*(1 - segT(t, 33, 36)); });
      s.fog = t > 19 && t < 23 ? kfog : null; kfog.far = lerp(200, 40, segT(t,19,20.5));
      gates.forEach((q,i) => { const t0 = 23.5 + i*.5, on = t < t0; const p = q.g.position, h = p.clone().add(V3(0,1,0));
        q.c.set(h.clone().add(V3(-1.2,1.2,0)), h.clone().add(V3(1.2,-1.2,0)), on); q.c2.set(h.clone().add(V3(1.2,1.2,0)), h.clone().add(V3(-1.2,-1.2,0)), on);
        q.pane.visible = !on; showBurst(q.b, h, (t - t0)/.7);
        q.beam.visible = !on && t < t0 + 3; beamBetween(q.beam, h, h.clone().add(V3(0,30,0))); q.beam.material.opacity = .8*(1 - segT(t, t0, t0 + 3)); });
      L[0].t = t < 10 ? 'Dying' : t < 23 ? 'The kill’s rewards' : t < 31 ? `Links lit: ${Math.min(7, Math.max(0, Math.floor((t - 23.5)/.5) + 1))} / 7` : 'The Eyrie Vault unseals';
      L[2].hide = !(t > 11 && t < 16); L[4].hide = !(t > 14.4 && t < 18); L[5].hide = !(t > 16 && t < 18.5);
      L[3].hide = !(t > 24 && t < 31); L[3].p.copy(sats[1]).add(V3(0,5,0));
      L[1].hide = !(t > 31); L[1].t = 'The Eyrie Vault, in the Spire’s pod'; L[1].p.set(-1.4, 14.2, -15);
    }};
};

// ---------- the dragon: Destabilised, kill to day 10 ----------
W.SC.dragon_destab = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:50, y0:-4, h:26, seed:95});
  const vb = new VB(); island(vb,-6,0,0,13,C.es,96); island(vb,22,-1,-4,8,C.es,97); island(vb,6,-2,22,7,C.es,98); island(vb,-26,-1,18,6,C.es,99); vb.build(s);
  const E = eyrie(s, {R:0, ring:9, n:6, h0:4, seed:100}); // pillars round the main island
  // coral by distance from the Eyrie (0,0)
  const corals = [[-2,1,4],[-9,1,-6],[3,1,-7],[22,0,-4],[24,0,-1],[6,-1,22],[-26,0,18],[-24,0,16]].map(([x,y,z]) => { const c = coralPatch(); c.position.set(x, y, z); s.add(c); c.userData.d = Math.hypot(x, z); return c; });
  const gz = [0,1,2].map(i => { const g = own(W.grazerModel()); s.add(g); return g; });
  const kept = own(W.grazerModel()); kept.position.set(-26, 4, 18); s.add(kept);
  const heart = heartBlock(s); heart.position.set(-24, 1.5, 21);
  const hz = new TH.Mesh(new TH.SphereGeometry(9, 24, 12, 0, PI*2, 0, PI/2), new TH.MeshBasicMaterial({color:'#ff9ae6', transparent:true, opacity:.08, depthWrite:false, side:TH.DoubleSide})); hz.position.set(-24, .5, 19); s.add(hz);
  const lead = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); s.add(lead);
  const wy = [0,1].map(i => { const w = own(W.wyrmModel()); s.add(w); return w; });
  const mem = [0,1,2].map(() => { const m = itemModel('phantom-membrane', .05); m.visible = false; s.add(m); return m; });
  const ing = own(W.brewerModel()); ing.position.set(6, -.5, 22); s.add(ing);
  const spill = [0,1,2,3].map(() => { const m = itemModel('awkward', .045); m.visible = false; s.add(m); return m; });
  const city = cityTower(s, 22, -4, 9), crumb = tiledBox('crumbled_purpur', 2.4, 1, 2.4).mat; city.bs.forEach(b => { b.userData.m0 = b.material; });
  const sh = [0,1].map(i => { const m = own(W.shulkerModel()); m.position.set(22 + (i ? 1.4 : -1.4), 9.7, -4 + (i ? .6 : -.6)); s.add(m); return m; });
  const sl = [0,1].map(i => { const m = W.shelllessModel(); m.scale.setScalar(.8); m.visible = false; m.position.copy(sh[i].position); s.add(m); return m; });
  const posts = [[-14,0,-4],[2,0,9]].map(([x,y,z]) => { const p = chainPost(); p.position.set(x, .5, z); s.add(p); return p; });
  const dome = new TH.Mesh(new TH.SphereGeometry(40, 32, 12, 0, PI*2, 0, PI/2), new TH.MeshBasicMaterial({color:'#9b6bff', wireframe:true, transparent:true, opacity:.07})); s.add(dome);
  // film time to in-game ticks from the kill
  const keys = [[0,0],[3,0],[7,6000],[13,24000],[19,48000],[23,72000],[29,168000],[35,240000],[44,240000]];
  const tick = t => { for (let i=1;i<keys.length;i++){ const a = keys[i-1], b = keys[i]; if (t <= b[0]) return lerp(a[1], b[1], ss((t - a[0])/(b[0] - a[0]))); } return 240000; };
  const fmt = k => { const d = Math.floor(k/24000), h = Math.floor((k % 24000)/1000), m = Math.floor((k % 1000)/1000*60); return d ? `${d} day${d > 1 ? 's' : ''} ${h} h` : k >= 1000 ? `${h} h ${m} min` : `${Math.floor(k/1200)} min ${Math.floor(k % 1200/20)} s`; };
  const marks = [[6000,'5 min'],[24000,'1 day'],[48000,'2 days'],[168000,'7 days'],[240000,'10 days']];
  const L = [{hud:true, t:''},{t:'Breath Grazers', p:V3(), hide:true},{t:'Wyrms', p:V3(), hide:true},{t:'Ingestor', p:V3(6, 5, 22)},{t:'Domain Coral', p:V3(-2,3,4)},{t:'Shulkers', p:V3(22, 12, -4)},{t:'A placed Heart: 48 blocks of shelter', p:V3(-24, 10, 19)}];
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:44, steps:[
      [0,'The domain is alive: Grazers in the breath, Wyrms above, coral glowing, shulkers on their city, posts holding.'],
      [3,'The dragon dies. At once the dome and storm go and the Chain Posts go inert and crumble.'],
      [3.6,'Every domain creature outside an active domain or a Heart’s zone is Destabilised: grey, shivering, 30% slower. Its clock started at the kill.'],
      [6,'5 minutes: the Breath Grazers die. The one on a lead was walked into a placed Heart’s zone, and it recovers.'],
      [12,'1 day: the Wyrms fall out of the sky, scattering their last membranes.'],
      [17.5,'2 days: Ingestors shrink back into End Brewers, spilling what they held. Coral starts to bleach at the Eyrie…'],
      [21,'…and the bleaching spreads outward to the domain’s edge over a further day.'],
      [27,'7 days: shulkers shed their shells and become Shellless Shulkers.'],
      [33,'10 days: the domain’s cities decay. Towers truncate and their purpur crumbles.'],
      [36,'What converted stays converted. Anything still alive recovers if the domain returns.']],
      cam(t){ return {p:kf([[0,30,26,36],[5,22,22,32],[8,4,18,40],[12,24,24,30],[17,26,14,40],[21,-6,30,44],[27,42,22,12],[33,42,20,14],[38,34,40,40],[44,36,40,36]],t), t:kf([[0,0,4,4],[5,-6,5,0],[8,-16,4,14],[12,0,8,0],[17,6,2,20],[21,0,0,6],[27,22,8,-4],[33,22,6,-4],[38,0,2,6],[44,0,2,6]],t)}; }},
    update(T){
      const t = this.ft, k = tick(t), dead = t > 3, sh0 = dead ? 1 : 0;
      E.tick(T);
      E.pillars.forEach(p => E.set(p, !dead));
      dome.visible = !dead; posts.forEach(p => { p.userData.anim(T); p.scale.set(1, dead ? Math.max(.01, 1 - (t-3)*2) : 1, 1); p.visible = !dead || t < 3.5; });
      const desta = (g, f, dieAt) => { const alive = k < dieAt; tint(g, '#8a8692', alive ? sh0*.75 : .9); if (dead && alive) g.position.x += Math.sin(T*40)*.04; return alive; };
      gz.forEach((g,i) => { const a = T*.2*(dead ? .7 : 1) + i*2.1; const gone = segT(k, 6000, 7200); g.position.set(-6 + Math.cos(a)*7, 6 + Math.sin(T + i)*.4 - gone*6, Math.sin(a)*7); g.rotation.y = -a; g.rotation.z = gone*1.4; g.userData.anim(T*(dead ? .4 : 1)); desta(g, 0, 6000); fadeG(g, 1 - segT(k, 6600, 9000)); });
      kept.position.set(-25 + Math.sin(T*.5)*.6, 4 + Math.sin(T)*.3, 19); kept.userData.anim(T); tint(kept, '#8a8692', dead && t < 5.5 ? .7 : 0);
      const pp = V3(-21, 1.2, 22); lead.geometry.attributes.position.array.set([pp.x, pp.y, pp.z, kept.position.x, kept.position.y - .7, kept.position.z]); lead.geometry.attributes.position.needsUpdate = true;
      wy.forEach((w,i) => { const a = T*.3*(i ? 1 : -1) + i*2, fall = segT(k, 24000, 26500); w.position.set(Math.cos(a)*(14 + i*4), lerp(13 + i*3, -1 + i, fall*fall), Math.sin(a)*(14 + i*4)); w.lookAt(Math.cos(a+.2)*(14+i*4), w.position.y - fall*4, Math.sin(a+.2)*(14+i*4)); w.userData.anim(T*(1 - fall*.9)); desta(w, 0, 24000); w.visible = k < 30000; });
      mem.forEach((m,i) => { m.visible = k > 24000 && k < 200000; const u = segT(k, 24000, 27000); const w = wy[i % 2].position; m.position.set(4 + i*3, lerp(10, 1.2, u), -3 + i*2); m.rotation.y = T; });
      const shr = segT(k, 48000, 50000); ing.scale.setScalar(lerp(2.4, 1, shr)); ing.userData.anim(T); tint(ing, '#8a8692', dead && shr < 1 ? .6 : 0);
      spill.forEach((m,i) => { m.visible = shr > .3; m.position.set(6 + Math.cos(i*1.6)*(1 + shr*2), lerp(4, .9, shr), 22 + Math.sin(i*1.6)*(1 + shr*2)); m.rotation.y = T + i; });
      corals.forEach(c => { const start = 48000 + c.userData.d/30*24000; c.userData.bleach(segT(k, start, start + 4000)); });
      sh.forEach((m,i) => { const shed = k > 168000; sl[i].position.y = lerp(9.7, 5.8, segT(k, 236000, 240000)); m.visible = !shed; sl[i].visible = shed; m.userData.anim(T); sl[i].userData.anim(T); tint(m, '#8a8692', dead && !shed ? .5 : 0); });
      const dec = segT(k, 240000 - 4000, 240000);
      city.bs.forEach((b,i) => { const lost = i > 9 - 1 - Math.round(dec*4); b.visible = !lost || dec < .01; b.material = dec > 0 && i % 2 ? crumb : b.userData.m0; });
      city.t.children[city.t.children.length-1].visible = dec < .5;
      const bar = marks.map(([v,n]) => k >= v ? `[${n}]` : n).join(' ▸ ');
      L[0].t = t < 3 ? 'Domain alive' : `After the kill: ${fmt(k)} · ${bar}`;
      L[1].hide = !(t < 8); L[1].p.copy(gz[0].position).add(V3(0,2,0));
      L[2].hide = !(t < 14.5); L[2].p.copy(wy[0].position).add(V3(0,2,0));
      L[3].t = shr > .5 ? 'Shrunk back to an End Brewer' : 'Ingestor';
      L[4].t = segT(k, 48000, 52000) > .5 ? 'Coral bleached' : 'Domain Coral';
      L[5].t = k > 168000 ? 'Shellless Shulkers' : 'Shulkers'; L[5].p.set(22, k > 240000 - 4000 ? 8 : 12.5, -4);
    }};
};

// ---------- the dragon: resummoning ----------
W.SC.dragon_resummon = () => {
  const s = new TH.Scene(); lights(s,.68,.8); atmos(s,{R:50, y0:-4, h:26, seed:101, top:'#140c20'});
  const vb = new VB(), sats = [];
  for (let i=0;i<5;i++){ const a = i/5*PI*2 + .5, x = Math.round(Math.cos(a)*38), z = Math.round(Math.sin(a)*38); island(vb, x, -1, z, 4, C.es, 160+i); sats.push(V3(x, 0, z)); }
  vb.build(s);
  const E = eyrie(s, {R:17, ring:11, n:10, h0:6, seed:102, top:(x,z,q) => C.es, plant:'bleached_domain_coral'});
  E.pillars.forEach(p => E.set(p, false));
  const corals = [[-6,1,6],[7,1,-5],[10,1,8],[-9,1,-8],[4,1,12]].map(([x,y,z]) => { const c = coralPatch(); c.position.set(x,y,z); s.add(c); c.userData.bleach(1); return c; });
  const gz = own(W.grazerModel()); s.add(gz);
  const fst = W.firstModel(); fst.scale.setScalar(.7); fst.position.copy(sats[2]).add(V3(0,.5,0)); s.add(fst);
  const ab = W.endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); ab.scale.setScalar(.6); ab.position.copy(fst.position); s.add(ab);
  const stumps = [[-12,0,4],[8,0,-12],[13,0,10]].map(([x,y,z]) => ({p:V3(x,.5,z), s:blk(s,'polished_void_slate_slab',x,.75,z), post:(() => { const q = chainPost(); q.position.set(x,.5,z); s.add(q); return q; })(), b:burst(s,'#c58cff')}));
  const gates = sats.map((p,i) => { const q = gate(s); q.g.position.copy(p); q.g.lookAt(0,p.y,0); const c = chain(s, 10), c2 = chain(s, 10); return Object.assign(q, {c, c2, both:i === 3}); });
  const pl = person(); s.add(pl);
  const heart = heartBlock(s); const hi = itemModel('dragon-heart', .06); s.add(hi);
  const cr4 = [1,3,6,8]; const crItems = cr4.map(() => { const m = bx(s,0,0,0,.7,.7,.7,'#ff7ad9',{glow:1}); m.visible = false; return m; });
  const beams = cr4.map(() => beamMesh(s, '#ff9ae6', .12));
  const fl = burst(s, '#ffe7ff'), cb = E.pillars.map(() => burst(s, '#ff7ad9'));
  const L0 = layer(s, 30, 70, 41, '#c9a3e0', .16); L0.g.position.y = 22;
  const D = dragon(s, .55);
  const L = [{hud:true, t:''},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true},{t:'Travelled both ways: stays open', p:V3(), hide:true}];
  return {scene:s, labels:L, cam:{fov:46},
    film:{dur:36, steps:[
      [0,'A slain Eyrie: bare pillars, bleached coral, crumbled posts, a Destabilised Grazer still inside its grace.'],
      [2,'Set the Dragon Heart on the block of bedrock in the floor of the nest’s hollow.'],
      [5,'Then End Crystals on the pillar tops. Four of them, placed by a player, are enough.'],
      [12,'The crystals feed the Heart. They are used up, and every pillar is crowned afresh.'],
      [14.5,'The dragon is reborn, rising out of the Heart. The Heart itself stays on its socket.'],
      [19,'The domain is active again: its storm returns, its survivors recover, coral regrows slowly, and the posts in view are replanted.'],
      [25,'The cluster’s links re-chain one by one, except any you travelled through both ways or took up.'],
      [29,'First who settled the old domain become Aberrant Endermen.'],
      [32,'A Heart left on the socket is a cluster anyone can revive; a pocketed one is one person’s decision.']],
      cam(t){ return {p:kf([[0,22,18,30],[2,14,14,18],[5,22,18,24],[12,18,16,22],[14.5,16,14,22],[19,24,22,30],[25,40,40,50],[29,30,20,36],[32,20,18,26],[36,24,22,32]],t), t:kf([[0,0,4,0],[2,0,7,0],[5,0,6,0],[12,0,8,0],[14.5,0,12,0],[19,0,6,0],[25,0,0,0],[29,sats[2].x*.6,2,sats[2].z*.6],[32,0,7,0],[36,0,6,0]],t)}; }},
    update(T, dt){
      const t = this.ft; E.tick(T);
      const pp = kf([[0,10,.5,14],[1.5,2.2,4.5,2.6],[4.5,2.2,4.5,2.6],[5,9,.5,6],[11,9,.5,6],[13,10,.5,14]], t); pl.position.copy(pp); pl.userData.walk(T, (t > 0 && t < 1.5) || (t > 4.5 && t < 5) || (t > 11 && t < 13)); pl.rotation.y = Math.atan2(-pp.x, -pp.z);
      hi.visible = t > 1.5 && t < 3; hi.position.copy(pp).lerp(V3(0,5.2,0), segT(t, 2, 3)).add(V3(0, 1.8*(1 - segT(t,2,3)), 0)); hi.rotation.y = T*2;
      heart.visible = t >= 3; heart.position.set(0, 4.95, 0); heart.rotation.y = T*.5; heart.scale.setScalar(1 + (t > 12 && t < 14 ? Math.sin(T*20)*.15 : 0));
      cr4.forEach((pi,j) => { const t0 = 5.5 + j*1.4, p = E.pillars[pi].top, m = crItems[j]; m.visible = t > t0 && t < 13.4; m.position.copy(p); m.rotation.set(T, T*1.3, 0);
        const b = beams[j]; b.visible = t > 12 && t < 13.4; beamBetween(b, p, V3(0,5,0)); b.material.opacity = .5 + Math.sin(T*12)*.3; });
      showBurst(fl, V3(0,5.4,0), (t - 13.2)/1);
      E.pillars.forEach((p,i) => { const t0 = 13.4 + i*.12; E.set(p, t > t0); showBurst(cb[i], p.top, (t - t0)/.5); });
      D.g.visible = t > 14.5; const ru = segT(t, 14.5, 18.5);
      if (t < 18.5){ D.at(V3(0, lerp(5, 18, ss(ru)), 0), V3(0, lerp(5, 18, ss(ru)), 5)); D.pose(['resummon', t - 14.5]); D.fade(cl((t - 14.5)*1.5)); }
      else { D.fade(1); along(D, u => V3(Math.cos(u*.32)*15, 18, Math.sin(u*.32)*15), t - 18.5 + 4.9); D.pose(['fly', T]); }
      const live = segT(t, 19, 22);
      L0.g.visible = live > 0; L0.mat.opacity = .16*live; L0.drift(dt);
      corals.forEach(c => c.userData.bleach(1 - segT(t, 20, 32)*.8));
      gz.position.set(-4 + Math.sin(T*.3)*3, 6 + Math.sin(T)*.4 + (t < 19 ? -1 : 0), 8 + Math.cos(T*.3)*3); gz.userData.anim(T*(t < 19 ? .4 : 1)); tint(gz, '#8a8692', t < 19 ? .75 : .75*(1 - segT(t, 19, 21))); if (t < 19) gz.position.x += Math.sin(T*40)*.04;
      stumps.forEach((q,i) => { const t0 = 20 + i*.6; q.post.visible = t > t0; q.post.userData.anim(T); q.s.visible = t <= t0; showBurst(q.b, q.p.clone().add(V3(0,1.2,0)), (t - t0)/.6); });
      gates.forEach((q,i) => { const t0 = 25.2 + i*.5, on = !q.both && t > t0, h = q.g.position.clone().add(V3(0,1,0));
        q.c.set(h.clone().add(V3(-1.2,1.2,0)), h.clone().add(V3(1.2,-1.2,0)), on, cl((t - t0)*3)); q.c2.set(h.clone().add(V3(1.2,1.2,0)), h.clone().add(V3(-1.2,-1.2,0)), on, cl((t - t0)*3)); q.pane.visible = !on; });
      const cv = t > 29.5; fst.visible = !cv; ab.visible = cv; fst.userData.anim && fst.userData.anim(T); ab.userData.anim(T);
      L[0].t = t < 2 ? 'Slain' : t < 5 ? 'The Heart on its socket' : t < 12 ? `End Crystals placed: ${Math.min(4, Math.max(0, Math.floor((t - 5.5)/1.4) + 1))} / 4` : t < 19 ? 'Reborn' : 'The domain is active again';
      L[1].hide = !(t > 3 && t < 14.5) && !(t > 32); L[1].t = 'Dragon Heart: the key, never used up'; L[1].p.set(0, 7.4, 0);
      L[2].hide = !(t > 19 && t < 25); L[2].t = 'Survivors recover'; L[2].p.copy(gz.position).add(V3(0,2,0));
      L[3].hide = !(t > 29); L[3].t = cv ? 'An Aberrant Enderman, once a First' : 'A First'; L[3].p.copy(fst.position).add(V3(0,4.6,0));
      L[4].hide = !(t > 25 && t < 29.5); L[4].p.copy(gates[3].g.position).add(V3(0,4,0));
    }};
};

// ---------- the dragon: the egg and the Draconic Compass ----------
W.SC.dragon_compass = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:60, y0:-4, h:24, seed:103});
  const vb = new VB(); for (let i=0;i<14;i++) island(vb, i*14, -1 + (i%3), (i%2)*4 - 2, 4.5 + (i%3), (x,z,q) => q > .9 ? 'worn_end_stone' : C.es, 170+i); vb.build(s);
  const E = new TH.Group(); s.add(E); const ey = eyrie(E, {R:12, ring:8, n:6, h0:4, seed:104}); E.position.set(200, -2, 30);
  const D = dragon(s, .5);
  const pl = person(); s.add(pl);
  const cmp = new TH.Group(); bx(cmp,0,0,0,1.6,.12,1.6,'#5a3d6e'); bx(cmp,0,.04,0,1.3,.12,1.3,'#e8e2c8'); const nd = new TH.Group(); bx(nd,0,.12,.3,.14,.06,.6,'#d14fc8',{glow:1}); bx(nd,0,.12,-.25,.12,.06,.5,'#2a1d36'); cmp.add(nd); s.add(cmp);
  const egg = eggBlock(s); egg.scale.setScalar(.7); const halo = bx(s,0,0,0,1.4,1.4,1.4,'#b05ad8',{glow:1, op:.2, add:1}); halo.material = halo.material.clone(); let k0 = 9, iv0 = 80;
  const pb = burst(s, '#b05ad8');
  const ow = new TH.Group(); s.add(ow); { const v = new VB(); for (let x=-6;x<=6;x++) for (let z=-6;z<=6;z++){ v.add(x,0,z,C.grass); v.add(x,-1,z,C.dirt); } v.build(ow); ow.position.set(196,-30,0); }
  const dist = t => t < 2 ? 16000 : t < 24 ? Math.round(16000*Math.pow(64/16000, segT(t, 2, 24))) : 64;
  const interval = d => d < 0 ? -1 : d <= 64 ? 8 : d >= 16000 ? 80 : Math.round(8 + (d - 64)/(16000 - 64)*72);
  let next = 0, lastP = -9, prev = 0;
  const L = [{hud:true, t:''},{t:'Draconic Compass', p:V3()},{t:'The egg, in the offhand', p:V3()},{t:'The nearest living dragon', p:V3(), hide:true}];
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:30, steps:[
      [0,'A cluster’s first kill drops the dragon egg. Hold it in the offhand and it pulses, faster as you near a living dragon.'],
      [3,'Craft it with an Eye for a Draconic Compass, and the needle points to the nearest living dragon.'],
      [7,'Both search two lattice cells around you. A living dragon is where it flies, or over its perch if it isn’t loaded.'],
      [12,'Far out, 16,000 blocks or more, the egg pulses every 80 ticks: once in four seconds.'],
      [18,'The pulse quickens steadily over the whole journey…'],
      [22,'…to every 8 ticks within 64 blocks: a fast heartbeat with the dragon overhead.'],
      [25,'Outside the End there is nothing to find. The compass spins and the egg lies still.']],
      cam(t){ const x = t < 25 ? lerp(0, 186, segT(t, 2, 24)) : 196; return t < 25 ? {p:V3(x - 3, 6, 13), t:V3(x + 3, 2.6, 0)} : {p:V3(204, -22, 12), t:V3(196, -27, 0)}; }},
    update(T, dt){
      const t = this.ft; ey.tick(T);
      if (t < prev){ next = 0; lastP = -9; } prev = t;
      const ow_ = t > 25;
      const x = lerp(0, 186, segT(t, 2, 24)); const pp = ow_ ? V3(196, -29.5, 0) : V3(x, 1 + (Math.round(x/14) % 3) - 1 + .5, 0);
      pl.position.copy(pp); pl.userData.walk(T, t > 2 && t < 24); pl.rotation.y = PI/2;
      along(D, u => V3(200 + Math.cos(u*.35)*12, 14, 30 + Math.sin(u*.35)*12), T); D.pose(['soar', T]);
      cmp.position.copy(pp).add(V3(-.6, 3.6, 1.6)); cmp.rotation.x = .9; egg.position.copy(pp).add(V3(2.2, 1.6, 2.4)); halo.position.copy(egg.position).add(V3(0,.5,0)); halo.material.opacity = .15 + (k0 < .3 && iv0 > 0 ? (1 - k0/.3)*.35 : 0);
      const dp = D.g.position, want = Math.atan2(dp.x - pp.x, dp.z - pp.z);
      nd.rotation.y = ow_ ? T*6 : want + Math.sin(T*3)*.05;
      const d = ow_ ? -1 : dist(t), iv = interval(d);
      if (iv > 0 && T >= next){ next = T + iv/20; lastP = T; }
      const k = T - lastP; k0 = k; iv0 = iv; egg.scale.setScalar(.7*(1 + (k < .25 && iv > 0 ? (1 - k/.25)*.25 : 0))); showBurst(pb, egg.position.clone().add(V3(0,.5,0)), k/.4);
      L[0].t = ow_ ? 'In the Overworld · no dragon to sense' : `Nearest living dragon: ${d.toLocaleString()} blocks · a pulse every ${iv} ticks (${(iv/20).toFixed(1)} s)`;
      L[1].p.copy(cmp.position).add(V3(0,.6,0)); L[2].p.copy(egg.position).add(V3(0,1.4,0));
      L[3].hide = !(t > 20 && t < 25); L[3].p.copy(dp).add(V3(0,4,0));
    }};
};
}
