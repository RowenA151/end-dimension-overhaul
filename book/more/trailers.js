// The bestiary's trailers: each creature on its own small set, shot like a film. A trailer plays by itself and loops;
// dragging swings the camera round. This file is the stage (sets, camera, particles, lights, sound cues); the trailers
// themselves are in trailers.<area>.js, one trailer(id, {...}) each. Scene ids are 'trailer_<creature id>'.
//
// trailer(id, {title, dur, biome, amb, key, fog:[near,far], set(X), upd(t, X, dt), shots, cues, caps, still})
//   shots: [t0, {on, a:[az, el, dist], b:[az, el, dist], fov, dy}]  az 0 looks at the set from +z; a moves to b until the next shot
//   cues:  [t0, X => ...]  one-shot events: X.emit (particles), X.flash (light), X.shake, X.snd (sound)
//   caps:  [t0, 'text']    '' clears it
{
const W = window.WK, {TH, C, V3, SC, RM, hn, rng, ss, seg, kf, M, bx, blk, isBlk, VB, atmos, skyBg, person, itemModel, btex} = W;
const rad = TH.MathUtils.degToRad, cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x)), lerp = (a, b, u) => a + (b - a)*u;
const OPEN = /plant|flower|_fan|coral$|breathbloom|carpet|cluster|_bud|rod$|chain|lantern|fronds|vine|sprout|limb|slab|stairs|wall|tendril$|sac$|nest$|cocoon|litter$|puff$|crystal$|torch|ladder|egg|joint|well$|stormglass|star$|glass|heart$|kelp|web|vein|dripstone/;

// ---------- sound: off until the reader turns it on; one trailer plays at a time ----------
let AC = null, live = null, on = false; const BUF = {};
let pack = null; // sounds.json holds every cue as base64 mp3; it is fetched the first time sound is turned on
const bytes = b => { const s = atob(b), a = new Uint8Array(s.length); for (let i=0;i<s.length;i++) a[i] = s.charCodeAt(i); return a.buffer; };
const buf = n => BUF[n] || (BUF[n] = (pack = pack || fetch('sounds.json').then(r => r.json())).then(p => new Promise((ok, no) => AC.decodeAudioData(bytes(p[n]), ok, no))).catch(() => null));
const marks = () => document.querySelectorAll('[data-act=sound]').forEach(b => { const v = b.closest('figure').querySelector('.v3d')?._v, me = on && v && v.S === live; b.setAttribute('aria-pressed', me); b.textContent = me ? 'Sound on' : 'Sound'; });
window.TRAILER = {
  sound(S){
    if (on && live === S){ on = false; marks(); return; }
    AC = AC || new (window.AudioContext || window.webkitAudioContext)(); if (AC.state === 'suspended') AC.resume();
    on = true; live = S; (S.sounds || []).forEach(buf); marks();
  }};
function play(S, n, vol=1, rate=1){
  if (!on) return;
  if (live !== S){ if (window.WORLD.views().some(v => v.S === live)) return; live = S; marks(); } // the page was turned: the next trailer takes over
  buf(n).then(b => { if (!b || !on) return; const s = AC.createBufferSource(), g = AC.createGain(); s.buffer = b; s.playbackRate.value = rate; g.gain.value = vol*.8; s.connect(g); g.connect(AC.destination); s.start(); });
}

// ---------- the sky: the mod's own dome (shaders/core/abyss_sky.fsh), so it has the same cloudy grain ----------
const SKY_F = `precision highp float; precision highp int;
uniform vec3 SkyColor, HazeColor; uniform vec2 Haze; uniform float Darken, Grain; in vec3 direction; out vec4 fragColor;
const float GRAIN_UP = 0.245;
const mat3 TURN = mat3(0.813019, 0.511292, -0.278534, -0.453759, 0.856168, 0.247141, 0.364833, -0.074543, 0.928084);

float hash(uint n) {
    n *= 1597334673u;
    n = (n ^ (n >> 15u)) * 2246822519u;
    return float((n ^ (n >> 13u)) >> 8u) / 16777215.0;
}

float noise(vec3 p) {
    const uvec3 K = uvec3(1597334673u, 3812015801u, 2798796415u);
    uvec3 a = uvec3(ivec3(floor(p))) * K, b = a + K;
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 near = vec4(hash(a.x ^ a.y ^ a.z), hash(b.x ^ a.y ^ a.z), hash(a.x ^ b.y ^ a.z), hash(b.x ^ b.y ^ a.z));
    vec4 far = vec4(hash(a.x ^ a.y ^ b.z), hash(b.x ^ a.y ^ b.z), hash(a.x ^ b.y ^ b.z), hash(b.x ^ b.y ^ b.z));
    vec4 z = mix(near, far, f.z);
    vec2 y = mix(z.xy, z.zw, f.y);
    return mix(y.x, y.y, f.x);
}

void main() {
    vec3 d = normalize(direction);
    float elev = asin(clamp(d.y, -1.0, 1.0)), up = max(d.y, 0.0);

    vec3 sky = SkyColor * (1.0 - Darken * up);
    float haze = mix(1.0, Haze.x, smoothstep(0.0, GRAIN_UP, elev)) * (1.0 - smoothstep(0.0, Haze.y, elev));
    vec3 color = mix(sky, HazeColor, haze);

    float grain = Grain * smoothstep(0.0, GRAIN_UP, elev);
    if (grain > 0.001) {
        vec3 p = TURN * d;
        float cloud = 0.5 * noise(p * 16.0);
        p = TURN * p;
        cloud += 0.3 * noise(p * 32.0 + 37.0);
        p = TURN * p;
        cloud += 0.2 * noise(p * 64.0 + 71.0);
        p = TURN * p;
        float speckle = noise(p * 260.0) - 0.5;
        color *= 1.0 - grain * (0.38 * (1.0 - cloud) - 0.12 * speckle);
    }
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(color + dither / 255.0, 1.0);
}`;
function dome(s, top, haze){
  if (!W.gl2) return;
  const m = new TH.Mesh(new TH.SphereGeometry(400, 32, 20), new TH.ShaderMaterial({glslVersion:TH.GLSL3, side:TH.BackSide, depthWrite:false, depthTest:false, fog:false, fragmentShader:SKY_F,
    vertexShader:'out vec3 direction; void main(){ direction = position; gl_Position = projectionMatrix*modelViewMatrix*vec4(position, 1.); }',
    uniforms:{SkyColor:{value:new TH.Color(top)}, HazeColor:{value:haze}, Haze:{value:new TH.Vector2(.85, .95)}, Darken:{value:.35}, Grain:{value:1}}}));
  m.renderOrder = -10; m.frustumCulled = false; m.onBeforeRender = (r, sc, cam) => { m.position.copy(cam.position); m.updateMatrixWorld(); m.modelViewMatrix.multiplyMatrices(cam.matrixWorldInverse, m.matrixWorld); }; s.add(m); return m;
}
W.dome = dome;
// ---------- the stage ----------
const AO = [1, .8, .64, .5], SWAY = /_fan|coral$|breathbloom|sprout|tendril|kelp|fern|roots|litter$/;
// a head that wanders on its own while its clip leaves it free: glances, held a moment, then somewhere else
const BUSY = /attack|bite|death|hurt|sleep|rest|roll|curl|swoop|leap|glide|charge|slam|pounce|spit|breath|roar|stare|gaze|shriek|scream|lash|bash|land|eat|feed|drink|graze|dig|burrow|sit|mourn|offer|consider|teleport|blink|swell|burst|windup|stomp|raise|pull|dive|tongue/;
function alive(A, X, i, dt){
  if (!A.ready || !A.g.visible || A.still) return;
  const h = A.bone('head'); if (!h) return;
  const free = BUSY.test(A.cur || '') || Math.abs(A.g.rotation.x) > .5 ? 0 : 1; A.lk = lerp(A.lk || 0, free, 1 - Math.exp(-dt*5));
  if (A.lk < .01) return;
  const beat = 1.7 + hn(i, 3, 9)*1.6, k = Math.floor(X.t/beat + i*.37), r = hn(k, i*7 + 1, 5), r2 = hn(k, i*7 + 2, 6);
  let yw = (r - .5)*1.1, pt = (r2 - .45)*.35;
  // half of the time it looks at whoever is nearest in front of it
  const who = r2 > .42 && X.people.concat(X.mobs).filter(o => o !== A && o.g.visible).map(o => ({o, d:o.g.position.distanceTo(A.g.position)})).filter(q => q.d > .8 && q.d < 11).sort((a, b) => a.d - b.d)[0];
  if (who){ const o = who.o, to = o.g.position.clone(); to.y += o.parts ? 1.5 : (o.h || 1)*o.g.scale.y*.7; A.wpos('head', EY); const y = Math.atan2(to.x - EY.x, to.z - EY.z) - A.g.rotation.y, a = Math.atan2(Math.sin(y), Math.cos(y)); if (Math.abs(a) < 1.7){ yw = cl(a, -.85, .85); pt = cl(Math.atan2(to.y - EY.y, Math.hypot(to.x - EY.x, to.z - EY.z)), -.45, .45); } }
  const e = 1 - Math.exp(-dt*7); A.ly = lerp(A.ly || 0, yw, e); A.lp = lerp(A.lp || 0, pt, e);
  h.rotation.y += A.ly*A.lk; h.rotation.x += A.lp*A.lk;
}
const EY = V3();
function stage(id, o){
  const s = new TH.Scene(), bi = window.BLK.biomes[o.biome] || {}, X = {s, mobs:[], people:[], wind:{value:0}, t:0, dt:0};
  const fc = new TH.Color(o.haze || bi.fog_color || '#24606e').multiplyScalar(o.hazeK ?? .55), f = o.fog || [14, 46];
  atmos(s, {biome:o.biome, R:o.motes || 16, n:o.moteN ?? 70, y0:-1, h:12, size:o.moteSize || 2, particle:o.mote, col:o.moteCol});
  s.background = skyBg(o.top || bi.sky_color || '#09181c', '#' + fc.getHexString()); s.fog = new TH.Fog(fc, f[0], f[1]); if (o.cave !== true) dome(s, new TH.Color(o.top || bi.sky_color || '#09181c').multiplyScalar(1.5), fc);
  s.add(new TH.AmbientLight(o.ambCol || '#cfd6ff', (o.amb ?? .5)*.74));
  s.add(new TH.HemisphereLight(o.skyCol || '#8fb4e8', o.bounce || '#5a4a34', (o.amb ?? .5)*.42)); // sky from above, ground from below
  const key = new TH.DirectionalLight(o.keyCol || '#fff3e0', (o.key ?? .85)*1.1), S0 = o.shadow || 13; key.position.set(...(o.keyAt || [7,15,9])); key.castShadow = true;
  Object.assign(key.shadow.camera, {left:-S0, right:S0, top:S0, bottom:-S0, near:1, far:o.far || 50}); key.shadow.mapSize.set(1024,1024); key.shadow.bias = -.0015; key.shadow.normalBias = .03; s.add(key);
  const rim = new TH.DirectionalLight(o.rimCol || '#9d86ff', (o.rim ?? .5)*1.9); rim.position.set(-7,5,-9); s.add(rim); X.key = key; X.rim = rim; // it follows the camera: always from behind and to one side, so a dark creature keeps its outline
  // blocks: put(x,y,z,id) by cell; y 0 is the layer whose top is the floor. Buried ones are never drawn.
  const cells = new Map(), K = (x,y,z) => x + ',' + y + ',' + z;
  X.put = (x, y, z, b) => { x = Math.round(x); y = Math.round(y); z = Math.round(z); if (b) cells.set(K(x,y,z), [x,y,z,b]); else cells.delete(K(x,y,z)); };
  X.cell = (x, y, z) => (cells.get(K(x,y,z)) || [])[3];
  X.has = (x, y, z) => cells.has(K(x,y,z));
  X.floor = (x, z) => { for (let y=14; y>-12; y--) if (cells.has(K(Math.round(x),y,Math.round(z)))) return y; return -99; };
  // land(R, top): an island; top(x, z, d) gives {h, b} (its height over the floor and top block) or null for no ground
  X.land = (R, top, o2={}) => { const cx = o2.x || 0, cz = o2.z || 0; for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const d = Math.hypot(x,z), n = hn(x+cx, z+cz, o2.seed || 3); if (d > R - n*1.6) continue; const r = top(x, z, d, n); if (!r) continue;
    const h = Math.round(r.h || 0), low = Math.round(Math.max(1, (1 - d/R)*(o2.deep || 4) + n*1.5)); for (let y=h; y>=Math.min(0,h)-low; y--) X.put(cx+x, (o2.y||0)+y, cz+z, y === h ? r.b || 'end_stone' : y > h-3 ? 'end_stone' : (o2.core || 'void_slate')); } };
  X.blk = (n, x, y, z, q={}) => { const m = blk(q.g || s, n, x, y, z, q); if (q.rx) m.rotation.x = q.rx; if (q.rz) m.rotation.z = q.rz; return m; };
  // one mesh a block type: buried faces left out, corners shaded where blocks meet (as the game's smooth lighting does),
  // and small plants that sway
  X.build = () => {
    const full = (x,y,z) => { const c = cells.get(K(x,y,z)); return !!c && !OPEN.test(c[3]); }, by = new Map(), rest = new VB();
    for (const c of cells.values()){ const b = c[3]; if (!W.isBlk(b)){ rest.add(c[0], c[1]-.5, c[2], b); continue; } if (!by.has(b)) by.set(b, []); by.get(b).push(c); }
    rest.build(s).forEach(m => { m.castShadow = m.receiveShadow = true; });
    for (const [b, list] of by){
      const {geo, mat} = bgeo(b), P = geo.attributes.position.array, N = geo.attributes.normal.array, U = geo.attributes.uv.array, q = P.length/12, pos = [], nor = [], uv = [], col = [], idx = [], lit = !!mat.emissiveMap, sway = SWAY.test(b);
      for (const [x,y,z] of list) for (let f=0;f<q;f++){
        const o = f*12, n = [Math.round(N[o]), Math.round(N[o+1]), Math.round(N[o+2])], ax = n[0] ? 0 : n[1] ? 1 : 2, square = Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2]) === 1 && Math.abs(N[o+ax]) > .99, rim = square && Math.abs(P[o+ax]) > .49;
        if (rim && full(x+n[0], y+n[1], z+n[2])) continue;
        const base = pos.length/3, ao = [];
        for (let k=0;k<4;k++){
          const px = P[o+k*3], py = P[o+k*3+1], pz = P[o+k*3+2]; pos.push(x+px, y-.5+py, z+pz); nor.push(N[o+k*3], N[o+k*3+1], N[o+k*3+2]); uv.push(U[(f*4+k)*2], U[(f*4+k)*2+1]);
          let a = 1;
          if (rim && !lit){ const v = [px,py,pz].map(w => w > .25 ? 1 : w < -.25 ? -1 : 0), t = [0,1,2].filter(w => w !== ax), at = (i1, i2) => { const c = [x+n[0], y+n[1], z+n[2]]; if (i1) c[t[0]] += v[t[0]]; if (i2) c[t[1]] += v[t[1]]; return full(...c) ? 1 : 0; };
            const e1 = at(1,0), e2 = at(0,1), c = at(1,1); a = AO[e1 && e2 ? 3 : e1 + e2 + c]; if (n[1] < 0) a *= .82; }
          else if (!lit && !square && py < 0) a = .72; // a plant's foot sits in shade
          ao.push(a); col.push(a, a, a);
        }
        // split the face along its brighter diagonal, so a dark corner doesn't smear across it
        if (ao[0] + ao[2] >= ao[1] + ao[3]) idx.push(base, base+2, base+1, base, base+3, base+2); else idx.push(base+1, base+3, base+2, base+1, base, base+3);
      }
      if (!idx.length) continue;
      const g = new TH.BufferGeometry(), F = TH.Float32BufferAttribute; g.setAttribute('position', new F(pos,3)); g.setAttribute('normal', new F(nor,3)); g.setAttribute('uv', new F(uv,2)); g.setAttribute('color', new F(col,3)); g.setIndex(idx);
      const m2 = mat.clone(); m2.vertexColors = true; if (sway) m2.onBeforeCompile = h => { h.uniforms.uT = X.wind; h.vertexShader = 'uniform float uT;\n' + h.vertexShader.replace('#include <begin_vertex>', 'vec3 transformed = vec3(position); float hk = fract(position.y + .5 + 100.); hk = hk < .01 ? 0. : hk; transformed.x += hk*(sin(uT*1.7 + position.x*.9 + position.z*.6)*.07 + sin(uT*3.1 + position.z*1.7)*.025); transformed.z += hk*cos(uT*1.3 + position.x*.7)*.05;'); };
      const m = new TH.Mesh(g, m2); m.castShadow = m.receiveShadow = true; s.add(m);
    } };
  // a creature, and a player; both cast shadows
  X.mob = (mid, q={}) => { const A = W.actor(q.on || s, mid, q); X.mobs.push(A); A.seq2 = seqOf(A); A.fly = flyOf(A);
    A.hurt = k => { if (A.mats) A.mats.forEach(m => { m.color.setRGB(1, 1-.62*k, 1-.62*k); }); }; return A; };
  X.player = shirt => { const g = person(shirt), P = {g, parts:g.userData.parts}; X.people.push(P); s.add(g); g.traverse(m => { if (m.isMesh){ m.castShadow = true; } });
    const mat = P.parts.body.material; P.hurt = k => mat.color.setRGB(1, 1-.62*k, 1-.62*k);
    P.at = (x, y, z, yaw) => { g.position.set(x, y, z); if (yaw !== undefined) g.rotation.y = yaw; };
    P.walk = (t, k=1) => { g.userData.walk(t, true); for (const n of ['right_leg','left_leg','right_arm','left_arm']) P.parts[n].rotation.x *= k; const b = .05 + Math.cos(t*1.8)*.05; P.parts.right_arm.rotation.z = b; P.parts.left_arm.rotation.z = -b; };
    P.path = (keys, t) => { const p = kf(keys, t), q = kf(keys, t+.12), b = kf(keys, t-.12), d = q.clone().sub(b); d.y = 0; g.position.copy(p); const sp = d.length()/.24; if (sp > .15) g.rotation.y = Math.atan2(d.x, d.z); P.walk(t, cl(sp/3)); return p; };
    P.look = (p, k=1) => { const d = p.clone().sub(g.position), y = Math.atan2(d.x, d.z) - g.rotation.y; const h = P.parts.head, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1.1, 1.1)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -1, 1)*k; h.rotation.set(e, a, 0, 'YXZ'); if (P.parts.hat) P.parts.hat.rotation.set(e, a, 0, 'YXZ'); };
    P.face = p => { g.rotation.y = Math.atan2(p.x - g.position.x, p.z - g.position.z); };
    P.arm = (x, z=0) => { P.parts.right_arm.rotation.set(-x, 0, -z); };
    P.hold = (n, sc=.045) => { const i = itemModel(n, sc); i.position.set(0, -.62, .22); i.rotation.set(Math.PI/2, Math.PI/2, 0); P.parts.right_arm.add(i); i.traverse(m => { if (m.isMesh) m.castShadow = true; }); return i; };
    return P; };
  // particles: real sprites from the game, pooled; they age through the particle's own frames
  const POOL = [];
  const sprite = () => { let p = POOL.find(q => !q.on); if (!p){ if (POOL.length > 260) return null; const m = new TH.Sprite(new TH.SpriteMaterial({transparent:true, depthWrite:false})); s.add(m); p = {m}; POOL.push(p); } p.on = true; p.m.visible = true; return p; };
  X.emit = (kind, at, q={}) => { const ks = window.BLK.particles[kind] || window.BLK.particles.portal, n = q.n ?? 12, r = q.r ?? .3, v = q.v || [0,.6,0], sp = q.sp ?? .8;
    for (let i=0;i<n;i++){ const p = sprite(); if (!p) return; const a = Math.random()*6.283, u = Math.random()*2-1, c = Math.sqrt(1-u*u), d = V3(c*Math.cos(a), u, c*Math.sin(a));
      if (q.flat) d.set(Math.cos(a), 0, Math.sin(a));
      p.k = ks; p.a = 0; p.life = (q.life ?? .9)*(.7 + Math.random()*.6); p.s = (q.size ?? .3)*(.7 + Math.random()*.6); p.g = q.g ?? 0; p.drag = q.drag ?? 1; p.fade = q.fade ?? true; p.grow = q.grow || 0;
      p.v = V3(...v).addScaledVector(d, sp*(.5 + Math.random()*.5)); p.m.position.copy(at).addScaledVector(d, q.shell ? r : r*Math.random());
      p.m.material.color.set(q.col || '#ffffff'); p.m.material.blending = q.add === false ? TH.NormalBlending : TH.AdditiveBlending; p.m.material.map = btex(ks[0]); p.m.material.opacity = q.op ?? 1; p.op = q.op ?? 1; p.m.material.needsUpdate = true; } };
  // block bits flying off something
  X.bits = (b, at, n=14, q={}) => { for (let i=0;i<n;i++) chips.push(Object.assign(chip(b), {a:0, life:.7 + Math.random()*.5, v:V3((Math.random()-.5)*(q.sp||3), 1 + Math.random()*(q.up||2.4), (Math.random()-.5)*(q.sp||3)), at:at.clone().add(V3((Math.random()-.5)*.6, Math.random()*.3, (Math.random()-.5)*.6))})); };
  const chips = [], free = {}; const chip = b => { const m = (free[b] = free[b] || []).pop() || blk(s, b, 0, 0, 0, {s:.12}); m.visible = true; return {m, b}; };
  const lamps = []; X.lamp = (p, col, i, dist=9) => { const l = new TH.PointLight(col, i, dist, 1.6); l.position.copy(p); s.add(l); return l; };
  const flashes = [0,1].map(() => X.lamp(V3(), '#ffffff', 0, 14)); let fi = 0;
  X.flash = (p, col, i=2.4, d=.5) => { const l = flashes[fi++ % 2]; l.position.copy(p); l.color.set(col); l.userData = {i, d, a:0}; };
  // a ring of light on the ground
  X.ring = (col, op=.8) => { const m = new TH.Mesh(new TH.RingGeometry(.94, 1, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, blending:TH.AdditiveBlending, depthWrite:false})); m.rotation.x = -Math.PI/2; m.visible = false; s.add(m); return m; };
  X.beam = (col, w=.08) => { const m = W.beamMesh(s, col, w); m.visible = false; m.set = (a, b, op=.85) => { m.visible = op > .01; m.material.opacity = op; W.beamBetween(m, a, b); }; return m; };
  X.orb = (col, r=.25) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 14, 10), new TH.MeshBasicMaterial({color:col})); m.visible = false; s.add(m); return m; };
  // steady streams, by the second rather than the frame: pour(key, rate, n => X.emit(...)) from upd
  const acc = {}; X.pour = (k, rate, f) => { acc[k] = (acc[k] || 0) + rate*X.dt; const n = acc[k]|0; if (n > 0){ acc[k] -= n; f(Math.min(n, 12)); } };
  // breath: a cone of the game's dragon breath from a mouth along dir
  X.breath = (k, at, dir, q={}) => X.pour(k, q.rate || 70, n => X.emit('dragon_breath', at, {n, r:.15, v:dir.clone().multiplyScalar(q.speed || 12).toArray(), sp:q.wide || 2, drag:q.drag ?? .6, g:q.g ?? 0, life:q.life || 1.1, size:q.size || .8, grow:1.4, col:q.col || '#4fc6d6', op:.42}));
  let shk = 0; X.shake = a => { shk = Math.max(shk, a); };
  X.snd = (n, v, r) => play(S, n, v, r);
  o.set(X);
  if (X.noBuild !== true) X.build();
  s.traverse(m => { if (m.isInstancedMesh) m.frustumCulled = false; });
  o.upd(0, X, 0); // places everything, so the camera has something to look at from the first frame
  // ---------- camera ----------
  const FO = V3(); let shot = -1, lastT = -1;
  const cam = t => {
    let i = 0; while (i+1 < o.shots.length && o.shots[i+1][0] <= t) i++;
    const [t0, q] = o.shots[i], t1 = i+1 < o.shots.length ? o.shots[i+1][0] : o.dur, u = q.lin ? cl((t-t0)/(t1-t0)) : ss((t-t0)/(t1-t0)), f = (q.on ? q.on(X, t) : X.focus || V3()).clone(); f.y += q.dy || 0;
    if (i !== shot || t === lastT || Math.abs(t - lastT) > .4) FO.copy(f); else FO.lerp(f, 1 - Math.exp(-Math.max(0, t - lastT)*(q.follow || 6))); shot = i; lastT = t;
    const b = q.b || q.a, az = rad(lerp(q.a[0], b[0], u)), el = rad(lerp(q.a[1], b[1], u)), d = lerp(q.a[2], b[2], u)*(o.zoom || 1), c = Math.cos(el), n = k => Math.sin(t*1.1*k + k*7)*.6 + Math.sin(t*2.3*k + k)*.4;
    const p = V3(FO.x + d*c*Math.sin(az), FO.y + d*Math.sin(el), FO.z + d*c*Math.cos(az)), w = d*.004 + shk*.12;
    p.x += n(1)*w; p.y += n(1.31)*w; if (shk > .01){ p.x += (Math.random()-.5)*shk*.3; p.y += (Math.random()-.5)*shk*.3; }
    if (o.cave !== true){ const fy = X.floor(p.x, p.z); if (p.y > fy - 6 && p.y < fy + .35) p.y = fy + .35; } // never under the ground
    const back = Math.atan2(p.x - FO.x, p.z - FO.z) + 2.25; X.rim.position.set(Math.sin(back)*10, 1.6, Math.cos(back)*10);
    return {p, t:FO.clone(), fov:lerp(q.fov || 40, q.fov2 || q.fov || 40, u), roll:rad(q.roll || 0)};
  };
  const caps = o.caps || [], cues = o.cues || [];
  const S = {scene:s, labels:[], cam:{fov:40}, title:o.title, bloom:o.bloom ?? 1, grade:o.grade ?? 1, sounds:[...new Set(cues.flatMap(c => [...String(c[1]).matchAll(/snd\('([^']+)'/g)].map(m => m[1])))], X,
    ft:RM ? (o.still || 4) : 0, playing:!RM,
    dark:t => Math.max(1 - t/.6, (t - o.dur + .5)/.5, 0) * (RM ? 0 : 1),
    film:{dur:o.dur, steps:[[0,'']].concat(caps), cam},
    update(T, dt, L, v){
      if (!X.mobs.every(m => m.ready)){ if (!RM) this.ft = 0; return; }
      if (!X.lit){ X.lit = true; if (v) v.dirty = true; X.mobs.forEach(A => A.g.traverse(m => { if (m.isMesh && !m.material.transparent) m.castShadow = m.receiveShadow = true; })); }
      let t = this.ft; if (t > o.dur){ t = this.ft = 0; }
      const back = t < X.t, step = back ? 0 : Math.min(.1, t - X.t);
      if (back){ POOL.forEach(p => { p.on = false; p.m.visible = false; }); chips.splice(0).forEach(c => { c.m.visible = false; free[c.b].push(c.m); }); }
      const t0 = back ? -1 : X.t; X.t = t; X.dt = step; X.wind.value = t; o.upd(t, X, step); X.mobs.forEach((A, i) => alive(A, X, i, step));
      (X.crystals || []).forEach(c => c.tick(t)); for (const [a, f] of cues) if (a > t0 && a <= t) f(X);
      for (const p of POOL){ if (!p.on) continue; p.a += step; if (p.a >= p.life){ p.on = false; p.m.visible = false; continue; }
        const u = p.a/p.life, mt = p.m.material, k = btex(p.k[Math.min(p.k.length-1, u*p.k.length|0)]); if (mt.map !== k) mt.map = k;
        p.v.y -= p.g*step; p.v.multiplyScalar(Math.exp(-p.drag*step)); p.m.position.addScaledVector(p.v, step); mt.opacity = p.op*(p.fade ? Math.min(1, (1-u)*1.8) : 1); p.m.scale.setScalar(p.s*(1 + p.grow*u)); }
      for (let i=chips.length-1;i>=0;i--){ const c = chips[i]; c.a += step; c.v.y -= 12*step; c.at.addScaledVector(c.v, step); const fy = o.flat === undefined ? .06 : o.flat; if (c.at.y < fy){ c.at.y = fy; c.v.set(0,0,0); } c.m.position.copy(c.at); c.m.rotation.set(c.a*4, c.a*3, 0); if (c.a > c.life){ c.m.visible = false; free[c.b].push(c.m); chips.splice(i,1); } }
      flashes.forEach(l => { const q = l.userData; if (!q.i) return; q.a += step; l.intensity = q.a >= q.d ? 0 : q.i*(1 - q.a/q.d); if (q.a >= q.d) q.i = 0; });
      shk *= Math.exp(-step*5);
    }};
  return S;
}
// seq2([[t0, clip, speed], ...], t): the last entry at or before t plays (at its speed), blended from the one before
const seqOf = A => (sched, t, bl=.22) => { let i = 0; while (i+1 < sched.length && sched[i+1][0] <= t) i++;
  const c = sched[i], p = sched[i-1], lt = Math.max(0, t - c[0]), sp = c[2] || 1; A.cur = c[1]; A.since = lt;
  A.pose(c[1], lt*sp + (c[3] || 0), p && p[1], p ? (c[0]-p[0])*(p[2]||1) + (p[3] || 0) : 0, p ? Math.min(1, lt/bl) : 1); };

// ---------- pieces of set, shared ----------
const SET = {
  // open ground: a flat-topped island in the biome's own blocks. o.top(n) picks the ground, o.hill the height of its swells
  isle(X, R, o={}){ X.land(R, (x, z, d, n) => { const v = SET.vein(x+(o.sx||0), z, o.seed || 5, 5); return {h: d < (o.flat ?? 6) ? 0 : Math.max(0, (v-.45)*(o.hill ?? 3)) * cl((d-(o.flat ?? 6))/4) - (d > R*.86 ? 1 : 0), b: (o.top || (() => 'end_stone'))(SET.vein(x, z, 21, 2), n)}; }, o); },
  // islands far off in the haze
  far(X, list){ list.forEach(([x,y,z,R], i) => X.land(R, (a, b, d, n) => ({h: (1-d/R)*R*.35 + n, b: 'end_stone'}), {x, y, z, seed:30+i, deep:R*.9})); },
  // scatter small plants on open ground: [[id, n], ...] within R, clear of o.clear
  strew(X, list, R, o={}){ let i = o.seed || 1; for (const [b, n] of list) for (let k=0, tries=0; k<n && tries<n*8; tries++){ i++; const a = hn(i,3,1)*6.283, d = Math.sqrt(hn(i,5,2))*R, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); if (o.clear && o.clear(x, z)) continue; const y = X.floor(x, z); if (y < -3 || y > 4 || OPEN.test(cellAt(X, x, y, z))) continue; X.put(x, y+1, z, b); k++; } },
  // a Parasol tree as ParasolTree.java grows it: a Pith trunk, thin limbs stepping up and out, flat tiers of Chorus Fronds, Driftvine at the rims
  parasol(X, x, z, h, o={}){ const r = rng(o.seed || (x*31+z*17+h)), y0 = X.floor(x, z), great = h > 14, crown = (cx, cy, cz, R) => { for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++){ const d = Math.hypot(a,b), g = Math.atan2(b,a), e = R + .45*Math.sin(g*3+cx) + .35*Math.sin(g*5+cz); if (d > e) continue; if (!X.has(cx+a,cy,cz+b)) X.put(cx+a, cy, cz+b, 'chorus_fronds'); if (d <= e-1.9) X.put(cx+a, cy+1, cz+b, 'chorus_fronds'); if (d > e-1.15 && r() < .55){ X.put(cx+a, cy-1, cz+b, 'chorus_fronds'); if (r() < .3){ const n = 1+(r()*3|0); for (let k=0;k<n;k++) X.put(cx+a, cy-2-k, cz+b, k === n-1 ? 'driftvine' : 'driftvine_plant'); } } } };
    const a0 = r()*6.283; let cx = x, cz = z; for (let i=1;i<=h;i++){ if (!great){ const t = Math.sin(Math.min(i*2.6/h, 1.57))*(o.lean ?? 3); const nx = x+Math.round(Math.cos(a0)*t), nz = z+Math.round(Math.sin(a0)*t); if (nx !== cx || nz !== cz) X.put(nx, y0+i-1, nz, 'chorus_pith'); cx = nx; cz = nz; } X.put(cx, y0+i, cz, 'chorus_pith'); if (great && i <= 4) for (const [p,q] of [[1,0],[-1,0],[0,1],[0,-1]]) X.put(x+p, y0+i, z+q, i === 2 && p === 1 ? 'budding_amethyst' : 'chorus_pith'); }
    for (const [p,q] of [[1,0],[0,-1],[-1,0]]) X.put(x+p*(great?2:1), y0+1, z+q*(great?2:1), 'chorus_pith');
    const n = o.limbs || 3; for (let i=0;i<n;i++){ const a = a0+3.6+i*6.283/n, L = (o.reach || 4)+(r()*2|0), y = y0+h-(i%2 ? 3 : 1); let q = [cx,y,cz]; for (let k=1;k<=L;k++){ const w = [cx+Math.round(Math.cos(a)*k), y+Math.round(.8*k), cz+Math.round(Math.sin(a)*k)]; while (q.join() !== w.join()){ const j = q[0] !== w[0] ? 0 : q[2] !== w[2] ? 2 : 1; q = q.slice(); q[j] += Math.sign(w[j]-q[j]); X.put(q[0], q[1], q[2], 'pith_limb'); } } crown(q[0], q[1]+1, q[2], (o.crown || 3)+(r()*2|0)); }
    if (great) crown(cx, y0+h, cz, (o.crown || 3)+1); return V3(cx, y0+h, cz); },
  // chorus as it grows wild
  chorus(X, x, z, s=1, o={}){ return W.chorusPlant(X.s, x, (o.y ?? X.floor(x, z)), z, s, o.type); },
  // a pool of void tears set in the ground; returns its middle
  pool(X, x, z, R, col='#5a3f8a'){ const y = X.floor(x, z); for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++) if (Math.hypot(a,b) <= R + hn(a+x,b+z,3)*.6 - .2){ X.put(x+a, y, z+b, null); X.put(x+a, y-1, z+b, 'void_slate'); X.put(x+a, y-2, z+b, 'end_stone');
      const t = btex('v:water_still', true), m = new TH.Mesh(new TH.PlaneGeometry(1,1), new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.7, transparent:true, opacity:.9})); m.rotation.x = -Math.PI/2; m.position.set(x+a, y-.12, z+b); m.receiveShadow = true; X.s.add(m); } return V3(x, y-.12, z); },
  // an obsidian tower of the dragon's ring, with its End Crystal (the vanilla model); returns the crystal
  tower(X, x, z, h, w=2){ const y = X.floor(x, z); for (let k=0;k<=h;k++) for (let a=-w;a<=w;a++) for (let b=-w;b<=w;b++){ if (Math.hypot(a,b) > w+.3 + (k < 3 ? .6 : 0)) continue; const v = SET.vein(a*3+x+b*2, k, 9); X.put(x+a, y+k, z+b, k < 3 && Math.hypot(a,b) > w-.5 ? 'blackstone' : v > .93 ? 'crying_obsidian' : 'obsidian'); } X.put(x, y+h, z, 'bedrock'); return SET.crystal(X, V3(x, y+h, z)); },
  crystal(X, at, sc=1){ const tx = new TH.TextureLoader().load('creatures/end-crystal.png'); tx.magFilter = tx.minFilter = TH.NearestFilter; const box = (sz, u, v, op) => { const g = new TH.BoxGeometry(...sz.map(q => q/16)), a = g.attributes.uv, [w,h,d] = sz, F = [[0,d,d,h],[d+w,d,d,h],[d,0,w,d],[d+w,0,w,d],[d,d,w,h],[d+w+d,d,w,h]]; F.forEach(([x,y,p,q], n) => { const L = (u+x)/64, T = 1-(v+y)/32, Rr = (u+x+p)/64, B = 1-(v+y+q)/32; a.setXY(n*4,L,T); a.setXY(n*4+1,Rr,T); a.setXY(n*4+2,L,B); a.setXY(n*4+3,Rr,B); }); return new TH.Mesh(g, op ? new TH.MeshBasicMaterial({map:tx, transparent:true, alphaTest:.05, side:TH.DoubleSide}) : new TH.MeshBasicMaterial({map:tx})); };
    const g = new TH.Group(), base = box([12,4,12],0,16), a = box([8,8,8],0,0,1), b = box([8,8,8],0,0,1), c = box([8,8,8],32,0); g.scale.setScalar(2*sc); g.position.copy(at); base.position.y = .125; c.scale.setScalar(.77); b.scale.setScalar(.875); a.add(b); b.add(c); g.add(base, a); X.s.add(g); X.crystals = (X.crystals || []).concat(g);
    g.heart = at.clone().add(V3(0, 1.7*sc, 0)); g.tick = t => { const y = Math.sin(t*4)/2+.5; a.position.y = .62+(y*y+y)*.1; const q = new TH.Quaternion().setFromAxisAngle(V3(.7071,0,.7071), 1.0472), e = new TH.Quaternion().setFromAxisAngle(V3(0,1,0), t*3); a.quaternion.copy(e).multiply(q); b.quaternion.copy(q).multiply(e); c.quaternion.copy(q).multiply(e); }; g.tick(0); return g; },
  // patches, not speckle: a smooth random 0..1 over the wall, so blocks sit in veins as they do in the world
  vein(x, y, sd=8, k=2.6){ const a = x/k, b = y/k, i = Math.floor(a), j = Math.floor(b), u = ss(a-i), v = ss(b-j), h = (p, q) => hn(i+p, j+q, sd); return cl((lerp(lerp(h(0,0),h(1,0),u), lerp(h(0,1),h(1,1),u), v) - .5)*1.75 + .5 + (hn(x*3+y, y*5-x, sd)-.5)*.14); },
  // a cave cut open toward the camera: floor, curved back wall, a lip of roof. o: wall(n, x, y), floor(n) pick blocks
  cave(X, o={}){
    const R = o.R || 12, H = o.H || 9, back = o.back || -6, wall = o.wall || (n => n < .1 ? 'void_slate' : n < .16 ? 'cobbled_void_slate' : 'end_stone'), fl = o.floor || (n => n < .08 ? 'cracked_end_stone_bricks' : 'end_stone');
    const bw = x => Math.round(back + Math.pow(Math.abs(x)/R, 2.4)*9 + (hn(x>>1, 5, 2)-.5)*1.4);
    X.back = bw;
    for (let x=-R;x<=R;x++) for (let z=back-3;z<=8;z++){
      const w = bw(x), n = hn(x, z, 4), up = o.bumpy === false ? 0 : (hn(x>>1, z>>1, 9) > .84 && Math.abs(x) > 3 ? 1 : 0);
      if (z > w){ for (let y=-1;y<=up;y++) X.put(x, y, z, fl(SET.vein(x,z+y*7,4,1.8))); X.put(x,-2,z,'void_slate');
        const roof = H - Math.round(Math.max(0, 3 - (z-w))*1.1) + (hn(x>>1,z>>1,6) > .6 ? 0 : 1); if (z < w + (o.roof ?? 5)) for (let y=roof;y<=H+2;y++) X.put(x, y, z, wall(SET.vein(x+y*3,z,8), x, y)); }
      else for (let y=-1;y<=H+2;y++) if (z > w-3) X.put(x, y, z, wall(SET.vein(x+z*2, y+z, 8), x, y));
    }
  },
  // hanging or standing spikes of stone
  spike(X, x, y, z, n, b='end_stone', up=false){ for (let i=0;i<n;i++) X.put(x, y + (up ? i : -i), z, b); },
};
// ---------- flight: a smooth line through [t, x, y, z] keys at a steady pace ----------
const line = (K, t) => { const n = K.length; if (t <= K[0][0]) return V3(K[0][1],K[0][2],K[0][3]); if (t >= K[n-1][0]) return V3(K[n-1][1],K[n-1][2],K[n-1][3]);
  let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], h = b[0]-a[0], u = (t-a[0])/h, p = K[i-1] || a, q = K[i+2] || b, out = [0,0,0];
  for (let j=1;j<4;j++){ const m0 = b[0] === p[0] ? 0 : (b[j]-p[j])/(b[0]-p[0])*h, m1 = q[0] === a[0] ? 0 : (q[j]-a[j])/(q[0]-a[0])*h, u2 = u*u, u3 = u2*u; out[j-1] = (2*u3-3*u2+1)*a[j] + (u3-2*u2+u)*m0 + (3*u2-2*u3)*b[j] + (u3-u2)*m1; }
  return V3(...out); };
// fly(keys, t, {bank, pitch, mid, yaw}): faces along the line, leans into its turns, noses up and down; mid = the height it turns about
const flyOf = A => (K, t, q={}) => { const p = line(K, t), v = line(K, t+.12).sub(line(K, t-.12)), v2 = line(K, t+.5).sub(line(K, t+.3)), hz = Math.hypot(v.x, v.z), sp = v.length()/.24, k = cl(sp/(q.min || 2));
  if (hz > .02) A.fy = Math.atan2(v.x, v.z); const y2 = Math.hypot(v2.x, v2.z) > .02 ? Math.atan2(v2.x, v2.z) : A.fy || 0, dy = Math.atan2(Math.sin(y2 - A.fy), Math.cos(y2 - A.fy));
  const mid = q.mid || 0; A.inner.position.y = -mid; A.g.position.copy(p).y += mid; A.g.rotation.set(-Math.atan2(v.y, Math.max(hz, .001))*(q.pitch ?? .8)*k, q.yaw ?? (A.fy || 0), -cl(dy*(q.bank ?? 1.2), -.75, .75)*k, 'YXZ'); A.v = v.divideScalar(.24); return p; };

const trailer = (id, o) => { SC['trailer_' + id] = () => stage(id, o); };
const cellAt = (X, x, y, z) => X.cell(x, y, z) || '';
window.TR = Object.assign({trailer, SET, line, cl, lerp, rad, yaw:(a, b) => Math.atan2(b.x-a.x, b.z-a.z), arc:(a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*cl(u))*h, 0))}, W);
}
