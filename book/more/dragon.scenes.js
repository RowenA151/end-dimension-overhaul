// Scenes for the dragon area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Domains and the Eyrie Sovereign. Films use the mod's own cluster-dragon GeckoLib model and its animations.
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
      const b = T*.3; along(D, u => V3(Math.cos(-u*.3)*10, 11 + Math.sin(u)*.6, Math.sin(-u*.3)*10), T); D.pose(['glide', T]);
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

// ---------- domains: the storm deck ----------

// ---------- domains: Endermen and the stare ----------

// ---------- domains: the Roost and its storm ----------

// ---------- domains: Chain Posts come back ----------

// ---------- the dragon: how it moves ----------

// ---------- the dragon: its patrol ----------

// ---------- the dragon: the charge and the fireball ----------

// ---------- the dragon: perch cycle, rest and waking ----------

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
      wy.forEach((w,i) => { const a = T*.3*(i ? 1 : -1) + i*2, fall = segT(k, 24000, 26500); w.position.set(Math.cos(a)*(14 + i*4), lerp(13 + i*3, -1 + i, fall*fall), Math.sin(a)*(14 + i*4)); w.lookAt(Math.cos(a+.2)*(14+i*4), w.position.y - fall*4, Math.sin(a+.2)*(14+i*4)); w.userData.anim(T - Math.max(0, t - 13)*.9); desta(w, 0, 24000); w.visible = k < 30000; });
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
}
