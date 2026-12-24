// Trailers for the Keeper's dungeon and the two Crawlers that build: Threshold Keeper, Shellward, Chainbound and Chorus Crawler.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn, blk} = window.TR;
const HALL = {biome:'deep_shelf', haze:'#1c2b30', hazeK:.6, top:'#05090b', fog:[14,46], amb:.36, ambCol:'#d6d2f4', key:.26, keyCol:'#ffe6d8', rim:.4, rimCol:'#7fb8ff', moteN:36, moteCol:'#7fd8c0', cave:true};
const low = (A, y=.6) => A.g.position.clone().add(V3(0,y,0));
// a hall of the Keeper's stone, cut open toward the camera
const hall = (X, R=11, H=9) => { for (let x=-R;x<=R;x++) for (let z=-8;z<=8;z++){ const e = SET.vein(x, z, 6, 2), ring = Math.round(Math.hypot(x,z)); X.put(x, 0, z, ring === 5 || ring === 6 ? 'chiseled_end_stone_bricks' : e < .16 ? 'cracked_end_stone_bricks' : e > .85 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); X.put(x, -1, z, 'end_stone'); }
  for (let x=-R;x<=R;x++) for (let y=1;y<=H;y++){ const n = SET.vein(x, y, 7, 2); X.put(x, y, -8, y === H ? 'void_slate_tiles' : y % 4 === 0 ? 'chiseled_end_stone_bricks' : n < .16 ? 'cracked_end_stone_bricks' : n > .86 ? 'void_slate_bricks' : 'end_stone_bricks'); }
  for (const x of [-R,R]) for (let z=-7;z<=1;z++) for (let y=1;y<=H;y++) X.put(x, y, z, SET.vein(z, y, 8, 2) < .2 ? 'cracked_end_stone_bricks' : 'end_stone_bricks');
  for (const [x,z] of [[-7,-5],[7,-5],[-9,2],[9,2]]) for (let y=1;y<=H;y++) X.put(x, y, z, y === 1 || y === H ? 'chiseled_end_stone_bricks' : 'void_slate_bricks');
  for (const [x,z,n] of [[-4,-6,4],[4,-6,3],[-7,-3,3],[7,-3,4]]) for (let k=0;k<n;k++) X.put(x, H-k, z, k === n-1 ? 'soul_lantern' : 'chain');
  for (const x of [-4,4]) X.lamp(V3(x,5,-5), '#a9c8ff', .4, 12); };

// ---------- the Keeper's own hall: shut on every side, dark, lit by a hole in its roof, a torch or two and what glows ----------
const DUSK = {...HALL, haze:'#0b1216', hazeK:.5, fog:[10,44], amb:.25, ambCol:'#b8a4c8', skyCol:'#8a90c8', bounce:'#3a2c40', key:.56, keyCol:'#f2e2fa', keyAt:[-3,16,-4], fixKey:true, shadow:19, rim:.12, rimCol:'#8f9cff', fill:.13, fillCol:'#e8cfe0', tint:'#fdeef6', lift:'#070a16', moteN:60, moteCol:'#b9cfe0', motes:10, expo:1.36, bloom:.9};
const DUST = {add:false, col:'#8d8672', op:.42, drag:2.2};
const dust = (X, p, n=16, sp=2.6, size=.6, up=.5) => X.emit('poof', p, {...DUST, n, flat:true, v:[0,up,0], sp, r:.35, size, life:1.2, grow:.8});
const sift = (X, x, z, n=8) => { X.emit('poof', V3(x,9.2,z), {...DUST, n, r:.7, v:[0,-1.2,0], sp:.35, size:.26, life:2.2, g:2.6, drag:.5, op:.5}); X.bits('end_stone_bricks', V3(x,9,z), 3, {sp:.8, up:.1}); };
const PILLARS = [[-7,-4],[6,-4],[-7,4],[6,4]];
const vaultHall = (X, o={}) => { const R = 11, H = 10, put = X.put, hole = o.hole || ((x,z) => Math.hypot((x+1.8)/1.2, (z+5.9)/1.1) < 3 + hn(x,z,2)*.9), wall = (a, y) => { const n = SET.vein(a, y, 7, 3.2); return y === 5 ? 'chiseled_end_stone_bricks' : y === 1 || y >= H-1 ? 'void_slate_bricks' : n < .2 ? 'cracked_end_stone_bricks' : n > .92 ? 'end_cobblestone' : 'end_stone_bricks'; };
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const e = SET.vein(x, z, 6, 2.2), r = Math.round(Math.hypot(x, z+4));
    put(x, 0, z, r === 3 ? 'chiseled_end_stone_bricks' : r < 3 ? (hn(x,z,5) < .3 ? 'cracked_end_stone_bricks' : 'end_stone_bricks') : e < .2 ? 'cracked_end_stone_bricks' : e > .9 ? 'end_cobblestone' : 'end_stone_bricks'); put(x, -1, z, 'void_slate');
    if (!hole(x, z)) for (let y=H;y<=H+1;y++) put(x, y, z, y === H && (x % 5 === 0 || z % 5 === 0) ? 'void_slate_bricks' : 'end_stone_bricks');
    if (Math.abs(x) === R || Math.abs(z) === R) for (let y=1;y<H;y++) put(x, y, z, wall(Math.abs(x) === R ? z : x, y)); }
  // the way in (+z) and the door it keeps (-z), with the vault behind it
  for (const [s, deep] of [[1,7],[-1,3]]) for (let k=0;k<=deep;k++) for (let x=-2;x<=2;x++) for (let y=0;y<=5;y++){ const z = s*(R+k), edge = Math.abs(x) === 2 || y === 0 || y === 5 || (k === deep && s < 0); put(x, y, z, edge ? (y === 0 ? 'void_slate_tiles' : k === 0 ? 'void_slate_bricks' : 'end_stone_bricks') : null); }
  for (const s of [1,-1]) for (let y=1;y<=4;y++) for (const x of [-2,2]) put(x, y, s*(R-1), y === 4 ? 'chiseled_end_stone_bricks' : 'void_slate_bricks');
  put(0, 1, -R-2, 'guarded_vault');
  for (const [x,z] of PILLARS) for (const [a,b] of [[0,0],[1,0],[0,1],[1,1]]) for (let y=1;y<H;y++) put(x+a, y, z+b, y === 1 || y === H-1 ? 'chiseled_end_stone_bricks' : SET.vein(x+a+b, y, 5, 2) < .3 ? 'end_stone_bricks' : 'void_slate_bricks');
  // what has come down since: heaps against the walls, and under the hole
  for (const [x,z,b] of [[-10,-10,2],[-9,-10,1],[-10,-9,1],[-10,-8,1],[-10,9,1],[-9,10,1],[10,-10,2],[9,-10,1],[10,-9,1]]) for (let y=1;y<=b;y++) put(x, y, z, hn(x,z,3) > .5 ? 'end_cobblestone' : 'mossy_end_cobblestone');
  for (const [x,z] of [[-8,-10],[-9,-9],[-10,-7],[8,-10],[9,-9],[-8,9],[-10,7],[-5,-9],[-3,-9],[4,-9]]) put(x, 1, z, 'end_cobblestone_slab');
  for (const [x,z,n] of [[-4,1,3],[4,-1,4],[-8,-1,3],[8,1,3],[-3,8,4],[3,7,3]]) for (let k=0;k<n;k++) put(x, H-1-k, z, k === n-1 && (o.lit || [[4,-1],[-8,-1]]).some(q => q[0] === x && q[1] === z) ? 'soul_lantern' : 'chain');
  for (const x of [-3,3]) put(x, 1, R-1, 'torch'); };
// The stage's Lambert shader takes every lamp away inside the key light's shadow, and this hall is all shadow: here only the key light is blocked.
const lampsInShade = X => { if (X.shaded || !X.mobs.every(m => m.ready)) return; X.shaded = true; X.s.traverse(o => { const m = o.material; if (!o.isMesh || !m || !m.isMeshLambertMaterial || m.userData.lis) return; m.userData.lis = true; const old = m.onBeforeCompile, k = 'lis' + old;
  m.onBeforeCompile = (h, R) => { old.call(m, h, R); h.vertexShader = 'varying vec3 vKF, vKB;\n' + h.vertexShader.replace('#include <lights_lambert_vertex>', '#include <lights_lambert_vertex>\nvKF = vKB = vec3(0.);\n#if NUM_DIR_LIGHTS > 0\nfloat kd = dot(geometry.normal, directionalLights[0].direction); vKF = saturate(kd)*PI*directionalLights[0].color; vKB = saturate(-kd)*PI*directionalLights[0].color;\n#endif');
    h.fragmentShader = 'varying vec3 vKF, vKB;\n' + h.fragmentShader.replace('reflectedLight.directDiffuse *= BRDF_Diffuse_Lambert( diffuseColor.rgb ) * getShadowMask();', 'reflectedLight.directDiffuse -= (gl_FrontFacing ? vKF : vKB)*(1. - getShadowMask()); reflectedLight.directDiffuse *= BRDF_Diffuse_Lambert( diffuseColor.rgb );'); };
  m.customProgramCacheKey = () => k; m.needsUpdate = true; }); };
// go(P, [[t,x,z], ...], t): a player along a line, at a steady pace and at rest where two keys agree; eyes(P, [[t, point or null], ...]) turns it smoothly
const glide = (K, t) => { const n = K.length; if (t <= K[0][0]) return V3(K[0][1],0,K[0][2]); if (t >= K[n-1][0]) return V3(K[n-1][1],0,K[n-1][2]); let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], p = K[i-1] || a, q = K[i+2] || b, h = b[0]-a[0], u = (t-a[0])/h, o = [0,0], d = (r, s) => r === s ? null : [(s[1]-r[1])/(s[0]-r[0]), (s[2]-r[2])/(s[0]-r[0])], z = v => !v || Math.hypot(v[0],v[1]) < .05, A = d(p,a), B = d(a,b), D = d(b,q);
  for (let j=0;j<2;j++){ const m0 = z(A) || z(B) ? 0 : (A[j]+B[j])/2*h, m1 = z(D) || z(B) ? 0 : (D[j]+B[j])/2*h, u2 = u*u, u3 = u2*u; o[j] = (2*u3-3*u2+1)*a[j+1] + (u3-2*u2+u)*m0 + (3*u2-2*u3)*b[j+1] + (u3-u2)*m1; } return V3(o[0],0,o[1]); };
const go = (P, K, t, X, at, k=1) => { const p = glide(K, t), d = glide(K, t+.05).sub(glide(K, t-.05)).divideScalar(.1), sp = Math.hypot(d.x, d.z), g = P.g; g.position.copy(p); g.rotation.x = g.rotation.z = 0; g.rotation.order = 'YXZ';
  const want = at ? Math.atan2(at.x-p.x, at.z-p.z) : sp > .3 ? Math.atan2(d.x, d.z) : P.ya ?? 0, df = Math.atan2(Math.sin(want-(P.ya ?? want)), Math.cos(want-(P.ya ?? want))); P.ya = X.dt > 0 && P.ya !== undefined ? P.ya + df*(1-Math.exp(-X.dt*13)) : want; g.rotation.y = P.ya;
  P.ph = X.dt > 0 ? (P.ph || 0) + X.dt*cl(sp/4.2, 0, 1.25) : 0; P.walk(P.ph, cl(sp/2.4)*k); P.sp = sp; P.parts.head.rotation.set(0,0,0); return p; };
const sway = (P, t, k=1) => { P.parts.body.rotation.y = 0; P.parts.right_arm.rotation.x -= .3*k; P.parts.right_arm.rotation.z -= .1*k; P.parts.left_arm.rotation.x -= .12*k*(1+Math.sin(t*2.1)*.4); };
// thrown or diving: the body turned by a about its middle, limbs out by k
const thrown = (P, y, a, k=1, t=0) => { const g = P.g, c = .9, f = V3(Math.sin(g.rotation.y),0,Math.cos(g.rotation.y)); g.rotation.x = a; g.position.y = y + c - c*Math.cos(a); g.position.addScaledVector(f, -c*Math.sin(a)); const b = P.parts; b.right_arm.rotation.set(-1.9*k+Math.sin(t*17)*.25*k, 0, .5*k); b.left_arm.rotation.set(-1.6*k-Math.sin(t*15)*.3*k, 0, -.6*k); b.right_leg.rotation.x = (.5+Math.sin(t*14)*.3)*k; b.left_leg.rotation.x = (-.6+Math.sin(t*13+1)*.3)*k; };

// ---------- the Keeper's body as loose stone: every piece can lie on the floor and find its place, or leave it ----------
// [bone, x, z, ex, ey, ez]: where it lies, from the Keeper's post, and how it is turned
const HEAP = [['foot_left',-1.0,1.5,.2,.5,1.5],['foot_right',.95,.25,1.4,-.4,.2],['shin_left',-.8,.45,1.5,.9,0],['shin_right',1.5,-.35,1.45,-.7,.3],['thigh_left',-.35,-1,1.5,.2,.3],['thigh_right',.7,-1.05,1.4,1.2,0],['pelvis',.6,-.7,.5,.7,.2],['waist',.9,-1.5,1.2,-.6,.5],['chest',-1.75,-.75,.9,.55,.28],['upper_arm_left',-2.3,.7,1.3,.5,.4],['upper_arm_right',1.75,.75,1.4,-.9,-.3],['forearm_left',-1.7,1.6,1.5,1.3,.1],['forearm_right',2.3,.1,1.5,.4,0],['hand_left',-2.6,1.7,.6,.4,1.2],['hand_right',1.15,1.75,.3,.9,.8],['chain_1',1.9,1.75,1.5,.8,0],['head',.35,1.45,-.12,.42,-.3]];
const M4 = () => new TH.Matrix4(), QT = () => new TH.Quaternion();
const rig = (K, heap, dx=0) => { const B = K.M.bones, own = {}; heap.forEach(h => { const b = B[h[0]], box = new TH.Box3(), inv = M4(); b.updateMatrixWorld(true); inv.copy(b.matrixWorld).invert();
    b.traverse(m => { if (!m.isMesh) return; let q = m.parent; while (q && !Object.values(B).includes(q)) q = q.parent; if (q !== b) return; m.geometry.computeBoundingBox(); box.union(m.geometry.boundingBox.clone().applyMatrix4(M4().multiplyMatrices(inv, m.matrixWorld))); });
    const e = QT().setFromEuler(new TH.Euler(h[3], h[4], h[5], 'YXZ')).multiply(QT().setFromAxisAngle(V3(0,1,0), Math.PI)); let low = 9; for (let i=0;i<8;i++){ const v = V3(i&1 ? box.max.x : box.min.x, i&2 ? box.max.y : box.min.y, i&4 ? box.max.z : box.min.z).divideScalar(16).applyQuaternion(e); low = Math.min(low, v.y); } own[h[0]] = {q:e, p:V3(h[1], -low-.03, h[2])}; }); return own; };
// f(name, i, posed {p, q}, lying {p, q}) moves p and q of the piece; anything not named keeps to its parent
const loose = (K, own, f) => { K.g.updateMatrixWorld(true); const B = K.M.bones, S = V3(), W0 = {}, W1 = {}, names = Object.keys(B), y = QT().setFromAxisAngle(V3(0,1,0), K.g.rotation.y);
  names.forEach(n => { W0[n] = B[n].matrixWorld.clone(); });
  names.forEach((n) => { const b = B[n], par = names.find(m => B[m] === b.parent), pw = par ? W1[par] : b.parent.matrixWorld; if (!own[n]){ W1[n] = pw.clone().multiply(b.matrix); return; }
    const p = V3(), q = QT(), s = V3(); W0[n].decompose(p, q, s); const lie = {p:own[n].p.clone().applyQuaternion(y).add(K.g.position), q:y.clone().multiply(own[n].q)}, o = f(n, p, q, lie) || {p, q};
    W1[n] = M4().compose(o.p, o.q, s); const L = pw.clone().invert().multiply(W1[n]); L.decompose(b.position, b.quaternion, S); }); };

// ---------- Threshold Keeper ----------
// a chain that burns gold: a bright copy laid over what is there, k 0..1
const gild = (o, dim) => { const ms = [], src = []; o.traverse(m => { if (m.isMesh) src.push(m); }); for (const m of src){ const a = Array.isArray(m.material) ? m.material[0] : m.material, g = new TH.MeshBasicMaterial({color:'#ffc24a', map:a.map || null, alphaTest:.3, transparent:true, opacity:0, blending:TH.AdditiveBlending, depthWrite:false, side:a.side, polygonOffset:true, polygonOffsetFactor:-1, polygonOffsetUnits:-1}), c = new TH.Mesh(m.geometry, g); c.castShadow = false; c.visible = false; m.add(c); c.userData.k = 1; if (dim) dim.traverse(q => { if (q === m) c.userData.k = .4; }); ms.push(c); } return k => ms.forEach(c => { c.visible = k > .01; c.material.opacity = k*c.userData.k; }); };
// loose ground jumping everywhere within its reach, more and more (u 0..1)
const jumpy = (X, key, c, R, u) => X.pour(key, 14+u*70, k => { for (let i=0;i<k;i++){ const a = Math.random()*6.283, r = Math.sqrt(Math.random())*R, p = V3(c.x+Math.cos(a)*r, .1, c.z+Math.sin(a)*r); X.bits(i%3 ? 'end_stone_bricks' : 'end_cobblestone', p, 1, {sp:.5, up:1.2+u*2.2}); if (Math.random() < .4) X.emit('poof', p, {...DUST, n:1, r:.1, v:[0,.4+u*.5,0], sp:.25, size:.3+u*.15, life:.5, op:.35+u*.2}); } });
const ASM = {foot_left:4.95, foot_right:5.1, shin_left:5.3, shin_right:5.45, thigh_left:5.7, thigh_right:5.8, pelvis:6.05, waist:6.4, chest:6.75, upper_arm_left:7.35, upper_arm_right:7.5, forearm_left:7.7, forearm_right:7.85, hand_left:8.0, hand_right:8.12, chain_1:8.3, head:8.5}, AT = .5; // when each piece leaves the floor
const FALL = {hand_left:.75, forearm_left:.82, chain_1:.8, hand_right:.86, forearm_right:.95, upper_arm_left:1.02, upper_arm_right:1.2, head:1.42, chest:1.5, waist:1.62, pelvis:1.7, thigh_left:1.78, thigh_right:1.8, shin_left:1.84, shin_right:1.88, foot_left:1.9, foot_right:1.95};
// its crew (anim/motion/CrewMotion, ThresholdKeeperRenderer.crew): degrees laid over whatever clip it is in; s seconds since one got out of its free arm, whole: how long that hangs slack
const CREW = {
  shape:u => u < .18 ? u/.18 : Math.cos((u-.18)*11)*(1-(u-.18)/.82)**2, turn(K, n, x, y, z){ const b = K.bone(n), r = Math.PI/180; if (b){ b.rotation.x += x*r; b.rotation.y += y*r; b.rotation.z += z*r; } },
  slack(K, s, whole){ if (s < 0 || s >= whole) return; const S = q => { q = Math.min(1, q); return q*q*(3-2*q); }, k = S(s/.18)*S((whole-s)/.3), sw = q => q < 0 ? 0 : 34*Math.exp(-1.5*q)*Math.sin(q*6.2), hang = (n, x, z) => { const b = K.bone(n), r = Math.PI/180; b.rotation.set(lerp(b.rotation.x, x*r, k), lerp(b.rotation.y, 0, k), lerp(b.rotation.z, z*r, k)); };
    CREW.turn(K, 'chest', 9*k, 0, 11*k); CREW.turn(K, 'head', 8*k, -14*k, 0); hang('upper_arm_left', sw(s)-9, -11); hang('forearm_left', .6*sw(s-.12)-4, 0); hang('hand_left', .8*sw(s-.24), 0); K.bone('upper_arm_left').position.y -= 2.2*k; } };
// X.hole: how many plates they have broken out through, 0 again wherever a part says nothing of it
const holes = X => { X.hole = 0; let skins = null, shown = 0; const load = K => { skins = []; const base = K.mats[0].map; window.WK.mobLoad('variants', V => { if (!V) return; V['keeper-holes'].forEach((u, i) => { const im = new Image(); im.onload = () => { const c = document.createElement('canvas'), b = base.image; c.width = b.width; c.height = b.height; const x = c.getContext('2d'); x.drawImage(b, 0, 0); x.drawImage(im, 0, 0, c.width, c.height); const T = new TH.CanvasTexture(c); T.magFilter = T.minFilter = TH.NearestFilter; T.generateMipmaps = false; skins[i+1] = T; }; im.src = u; }); }); skins[0] = base; };
  X.fresh.push({back(){ X.hole = 0; }, draw(){ const K = X.K; if (K.ready && !skins && K.mats[0].map.image) load(K); const n = X.hole; if (!skins || n === shown || !skins[n]) return; shown = n; K.mats.forEach(m => { if (skins.includes(m.map)) m.map = skins[n]; }); }}); };
// a part where it stands about in its hall: none of the fight's chain, key or beams
const quietKeeper = (X, K, kp, t) => { X.key.intensity = X.k3; X.sun.material.uniforms.o.value = .2; X.links.forEach(m => m.visible = false); X.au?.forEach(f => f(0)); [X.key2, X.gl, X.gl2, X.aw].forEach(m => m.visible = false); X.mend.intensity = X.dl3.intensity = 0; X.Pw.g.visible = X.Dw.g.visible = false; if (K.ready && K.bone('chain_1')) K.bone('chain_1').visible = true;
  const eye = K.ready ? K.bone('head').localToWorld(V3(0,2,-10)) : V3(0,3,-4), b = X.rim.position, h = Math.hypot(b.x, b.z) || 1; X.eyeM.color.set('#5fffc8').multiplyScalar(1.2); X.glow.position.copy(eye).add(V3(0,.1,.5)); X.glow.intensity = .32; X.lan.position.set(kp.x+b.x/h*2.3, 3.6, kp.z+b.z/h*2.3); X.lan.intensity = 1.25; X.torch.intensity = 1.5+Math.sin(t*11)*.1; };
window.TR.HEAP = {rig, loose, HEAP, ASM, AT, FALL}; // the book's own film of the Keeper lies and falls the same way
const DIE = 29.95, HIT = [18.35, 18.95, 19.55, 29.73]; // when it starts to come apart; when the sword lands
trailer('threshold-keeper', {...DUSK, title:'Threshold Keeper', dur:37.5, still:10, slow:[[22.26,22.5,.35],[29.72,29.98,.35]],
  set(X){ vaultHall(X); const K = X.K = X.mob('threshold-keeper'); K.still = true; K.stiff = true; X.P = X.player(); X.sw = X.P.hold('sword', .05);
    X.links = Array.from({length:24}, (_, i) => { const m = blk(X.s,'chain',0,0,0,{s:.55}); m.visible = false; return m; }); X.key2 = window.WK.itemModel('trial-key', .05); X.key2.visible = false; X.key2.traverse(m => { if (m.isMesh){ m.material = m.material.clone(); m.material.emissive = m.material.color.clone().multiplyScalar(.55); if (m.material.map) m.material.emissiveMap = m.material.map; } }); X.s.add(X.key2);
    X.pebbles = Array.from({length:16}, (_, i) => { const m = blk(X.s, ['end_stone_bricks','end_cobblestone','void_slate_bricks'][i%3], 0, 0, 0, {s:.13+hn(i,2,2)*.2}); m.castShadow = true; const a = hn(i,1,4)*6.283, r = 1.4+hn(i,3,4)*1.8; m.userData = {x:Math.cos(a)*r, z:-4+Math.sin(a)*r*.8, r:hn(i,7,7)*3, t:5.1+i*.21}; return m; });
    X.glow = X.lamp(V3(), '#a4ecdc', 0, 8); X.torch = X.lamp(V3(0,2.4,9.6), '#ff9440', 1.5, 12); X.lan = X.lamp(V3(4,6,-1), '#a8b4ff', .9, 7.5); X.gl = X.beam('#5fffc8', .13); X.gl2 = X.beam('#eafff8', .05);
    X.sun = X.shaft(V3(-2.1,10.4,-6.8), V3(-.1,-.1,-4), 3, '#a9c9ff', .2);
    X.eyeM = new TH.MeshBasicMaterial({color:'#5fffc8'}); X.eye = new TH.Mesh(new TH.BoxGeometry(2.7,1.7,.3), X.eyeM); X.eye.position.set(0,2,-9.55); },
  upd(t, X, dt){ if (X.k3){ X.key.intensity = X.k3; X.sun.material.uniforms.o.value = .2; }
    lampsInShade(X); const K = X.K, P = X.P; if (K.ready && !X.lie){ X.au = [gild(K.bone('chain_1'), K.bone('keystone')), ...X.links.map(m => gild(m))]; K.bone('head').add(X.eye); X.lie = rig(K, HEAP); X.wreck = rig(K, HEAP.map(h => h[0] === 'head' ? ['head',.75,3.0,-.1,.5,-.12] : [h[0], h[1]*1.15, h[2]+.5, h[3]+.2, h[4]-.7, h[5]])); }
    // the Keeper: its post, a stride out, a stand
    const kp = glide([[0,0,-4],[10.6,0,-4],[12.2,0,-2.6],[26.15,0,-2.6],[27.05,1.3,-1.2],[40,1.3,-1.2]], t), yawTo = p => yaw(kp, p);
    const PK = [[0,.3,16],[3.3,-.9,1],[5.3,-.9,1],[6.3,-1.7,3],[8.6,-1.7,3],[10.4,.4,4.8],[13.3,.4,4.6],[13.85,.35,-.5],[14.75,.35,-.5],[15.75,2.6,3.6],[16.9,2.6,3.6],[18.1,.35,-.75],[19.75,.35,-.75],[20.5,1.2,.6],[21.45,1.2,.6],[22.35,2.3,3.0],[22.75,2.5,3.7],[23.6,2.5,3.7],[24.3,4.6,6.3],[25.3,8.25,6.7],[26.3,8.25,6.7],[26.95,8.5,3.7],[27.7,5.6,2.6],[28.3,5.6,2.6],[28.75,5.6,2.6],[29.55,2.55,.25],[29.95,2.5,.2],[30.7,5.2,3.3],[33.7,5.2,3.3],[35.4,1.3,2.5],[38,1.3,2.5]];
    const pp = glide(PK, t), face = t < 10.6 ? 0 : t < 24.1 ? yawTo(pp) : t < 26.4 ? yawTo(V3(6.6,0,4.6)) : yawTo(t < 29 ? pp : V3(2.5,0,.25)); K.fa = dt > 0 && K.fa !== undefined ? K.fa + Math.atan2(Math.sin(face-K.fa), Math.cos(face-K.fa))*(1-Math.exp(-dt*(t > 14.7 && t < 16.3 || t > 21.3 && t < 23 ? .6 : 5))) : face; K.at(kp, K.fa);
    K.seq2([[0,'emerge',1e-6,1.6],[9.15,'emerge',1,1.6],[10.6,'walk'],[12.25,'chain_pull'],[14.05,'combat_stance'],[14.65,'sweep'],[16.1,'vulnerable',.72],[19.85,'phase_shift'],[21.05,'combat_stance'],[21.42,'slam'],[22.78,'combat_stance'],[24.15,'glare',1.02],[25.95,'combat_stance'],[26.1,'stalk'],[26.85,'sweep'],[28.05,'sweep_again'],[28.95,'vulnerable'],[DIE,'death']], t, .16);
    // the pieces
    if (K.ready){ const B = K.M.bones, R = K.M.rest.root.p; if (t < 10.6 || t > DIE) B.root.position.y = R.y; K.g.position.y = 0;
      if (t < 9.2){ const wake = seg(t,2.2,4.4); if (t < 8.5){ B.visor_top.rotation.x = -.02+.9*seg(t,3.55,3.75)*(1-seg(t,4.5,4.65)); B.visor_bottom.rotation.x = -.75*seg(t,3.6,3.8)*(1-seg(t,4.5,4.65)); }
        loose(K, X.lie, (n, p, q, L) => { const a = ASM[n], u = cl((t-a)/AT), j = (t > 2.2 && u < 1 ? 1 : 0)*wake*.028; if (u >= 1) return null; const e = u*u*u, up = V3(Math.sin(t*41+a*9), Math.abs(Math.sin(t*37+a*5)), Math.sin(t*43+a*3)).multiplyScalar(j), hop = n === 'head' && t > 4.2 ? 0 : 0;
          return {p:L.p.clone().lerp(p, e).add(V3(0, Math.sin(Math.PI*Math.sqrt(u))*.7*(1-u*.4)+hop, 0)).add(up), q:L.q.clone().slerp(q, Math.pow(u,1.4))}; }); }
      else if (t > DIE){ const s = t-DIE, hit = X.hitP;
        loose(K, X.wreck, (n, p, q, L) => { const a = FALL[n], u = s-a; if (u <= 0) return null; const h = Math.max(.1, p.y-L.p.y), T = Math.sqrt(2*h/13), v = u/T;
          if (v < 1) return {p:V3(lerp(p.x,L.p.x,v*(n === 'head' ? .45 : 1)), p.y-h*v*v, lerp(p.z,L.p.z,v*(n === 'head' ? .45 : 1))), q:q.clone().slerp(L.q, v*v*.85)};
          const w = u-T; if (n === 'head'){ const r = 1-Math.pow(1-cl(w/1.15),2.2), x = lerp(p.x,L.p.x,.45), z = lerp(p.z,L.p.z,.45), roll = QT().setFromAxisAngle(V3(1,0,.12).normalize(), (r-1)*6.283), lift = Math.abs(Math.sin(cl(w/1.15)*Math.PI*2.5))*.42*Math.pow(1-cl(w/1.15),1.5); return {p:V3(lerp(x,L.p.x,r), L.p.y+lift+.1*Math.sin(r*Math.PI), lerp(z,L.p.z,r)), q:roll.multiply(L.q)}; }
          const bo = Math.exp(-w*7)*Math.abs(Math.sin(w*13))*.16; return {p:L.p.clone().add(V3(0,bo,0)), q:q.clone().slerp(L.q, 1-.15*Math.exp(-w*9)*Math.cos(w*20))}; }); }
      K.g.updateMatrixWorld(true); }
    K.hurt(HIT.some(h => t > h && t < h+.2) ? .62 : 0);
    // its Eye
    const eye = K.ready ? K.bone('head').localToWorld(V3(0,2,-10)) : V3(0,3,-4), chg = seg(t,24.2,25.55)*(t < 25.75 ? 1 : 0), bare = t > 17.1 && t < 19.8 || t > 29.1 && t < DIE ? 1 : 0, out = t > 32.4 ? Math.max(0, (1-seg(t,33.2,34))*(hn(t*14|0,3,3) > .35 ? 1 : .25)) : 1, lit = t < 3.45 ? 0 : t < 4 ? (hn(t*18|0,2,2) > .45 ? 1 : .1) : 1, pw = lit*out*(1+chg*1.6+bare*.5); X.eyeM.color.set('#5fffc8').multiplyScalar(.05+pw*1.25); X.ei = pw;
    X.glow.position.copy(eye).add(V3(Math.sin(K.fa || 0),.1,Math.cos(K.fa || 0)).multiplyScalar(.5)); X.glow.intensity = pw*.3;
    { const b = X.rim.position, h = Math.hypot(b.x, b.z) || 1; X.lan.position.set(kp.x+b.x/h*2.3, 3.6, kp.z+b.z/h*2.3); X.lan.intensity = t < 4.8 ? .5 : 1.25*(t > 30.5 ? .75 : 1); } // a cold edge behind it, wherever it is seen from
    X.torch.intensity = 1.5+Math.sin(t*11)*.1+Math.sin(t*17.3)*.08;
    // the player
    const kc = kp.clone(); let look = t < 3.3 ? null : t > 14.75 && t < 15.55 || t > 21.4 && t < 22.45 || t > 24 && t < 25.15 || t > 30.05 && t < 30.6 ? null : kc; if (t > 34) look = X.key2.position; go(P, PK, t, X, look); sway(P, t);
    if (t > 13.22 && t < 14.55){ const u = cl((t-13.22)/.63); if (u < 1) thrown(P, Math.sin(u*Math.PI)*.75, .55*Math.sin(u*Math.PI), Math.sin(u*Math.PI), t); else { const w = cl((t-13.85)/.6); P.g.rotation.x = .38*(1-w); P.parts.right_leg.rotation.x = -.7*(1-w); P.parts.left_leg.rotation.x = .5*(1-w); } }
    P.hurt(t > 13.2 && t < 13.45 ? .7 : 0);
    if (t > 22.1 && t < 23.6){ const u = cl((t-22.1)/.6), w = cl((t-22.7)/.8); if (u < 1) thrown(P, Math.sin(u*Math.PI)*.4, u*1.35, .9, t*.5); else { P.g.rotation.x = 1.35*(1-ss(w)); const c = .9, a = P.g.rotation.x; P.g.position.y = .25*(1-ss(w))+(c-c*Math.cos(a))*.35; P.parts.right_arm.rotation.x = -2.4*(1-ss(w))-.3; P.parts.left_arm.rotation.x = -2.2*(1-ss(w)); P.parts.left_leg.rotation.x = -.9*Math.sin(w*Math.PI); } }
    if (t > 25.25 && t < 26.4){ const k = seg(t,25.25,25.45)*(1-seg(t,26.1,26.4)); P.g.rotation.x = -.1*k; P.parts.right_leg.rotation.x = -.5*k; P.parts.left_leg.rotation.x = .2*k; }
    for (const h of HIT.slice(0,3)){ const u = (t-h+.34)/.6; if (u > 0 && u < 1) P.g.position.y = Math.sin(u*Math.PI)*.45; P.swing(t, h-.13); }
    { const u = (t-29.3)/.62; if (u > 0 && u < 1){ P.g.position.y = Math.sin(u*Math.PI)*1.15; P.g.rotation.x = .22*Math.sin(u*Math.PI); P.parts.right_arm.rotation.x = -2.7*(1-seg(t,29.66,29.78))-.7; P.parts.right_leg.rotation.x = .7*Math.sin(u*Math.PI); P.parts.left_leg.rotation.x = -.8*Math.sin(u*Math.PI); } }
    if (t < 1.6) P.parts.head.rotation.y = Math.sin(t*2.6)*.35; else if (look || t < 3.4) P.look(t > 34 ? look : t < 5 ? V3(0,.6,-3) : t > 25.2 && t < 26.3 ? V3(5,1.5,0) : t > DIE ? V3(1.4,lerp(2,.4,seg(t,30.8,31.8)),0) : eye);
    // its chain, thrown and hauled in
    const th = seg(t,12.8,13.0), ck = t < 12.8 || t > 13.95 ? 0 : Math.max(.03, th), from = K.ready ? K.bone('hand_right').localToWorld(V3(0,-5,0)) : kc, to = P.g.position.clone().add(V3(0,1.05,0)), en = from.clone().lerp(to, ck), n = X.links.length, L = en.distanceTo(from), slack = (t < 13.08 ? (1-seg(t,13.0,13.08))*.35+.02 : t > 13.5 ? .5*(1-cl((t-13.5)/.4)) : 0); const dir = en.clone().sub(from).normalize();
    X.links.forEach((m, i) => { const d = i*.5; m.visible = ck > .02 && d < L; if (!m.visible) return; const at = e => { const p = from.clone().addScaledVector(dir, e); p.y += Math.sin(e/L*Math.PI)*slack*(1+Math.sin(e*1.1-t*26)*.5); return p; }; m.position.copy(at(d)); m.quaternion.setFromUnitVectors(V3(0,1,0), at(d+.1).sub(at(d-.1)).normalize()); m.rotateY(i%2 ? 1.57 : 0); });
    if (K.ready && K.bone('chain_1')) K.bone('chain_1').visible = !(ck > .02);
    // the chain burns gold while it winds up
    if (X.au){ const up = (a,b,c) => t < a || t > c ? 0 : t < b ? .25+.75*seg(t,a,b) : 1-seg(t,b,c), au = Math.max(up(12.25,12.85,13.9), up(14.65,15.6,16.1), up(21.42,22.15,22.6), up(26.85,27.7,28.85)); X.au.forEach(f => f(au*.9)); }
    // the ground jumps everywhere a sweep or the slam will reach; then the slam's dust runs out along the floor
    for (const [a, b, R] of [[14.65,15.68,4.5],[21.42,22.25,5],[26.85,27.88,4.5],[28,28.53,4.5]]) if (t > a && t < b) jumpy(X, 'jump', kp, R, seg(t,a,b));
    const w = (t-22.27)/.5; if (w > 0 && w < 1) X.pour('wave', 260, k => { for (let i=0;i<k;i++){ const a = Math.random()*6.283, r = .8+w*4.4; X.emit('poof', V3(kp.x+Math.cos(a)*r,.12,kp.z+Math.sin(a)*r), {...DUST, n:1, r:.12, v:[Math.cos(a)*2.4,1.5*(1-w),Math.sin(a)*2.4], sp:.4, size:.62, life:.65, op:.7}); } });
    // the Glare: air streams into the Eye from all before it, then the burn
    const aim = V3(5.45,1.7,3.75), g = t > 25.68 && t < 26.12; X.gl.visible = X.gl2.visible = false; if (t > 24.3 && t < 25.68)X.pour('gl', 50+110*chg, k => { for (let i=0;i<k;i++){ const a = K.fa+(Math.random()-.5)*1.9, d = 1.2+Math.random()*3.8, o = V3(Math.sin(a)*d, (Math.random()-.45)*d*.7, Math.cos(a)*d), life = .3+d*.09; X.emit('end_rod', eye.clone().add(o), {n:1, r:.05, v:[-o.x/life,-o.y/life,-o.z/life], sp:0, size:.11+.05*chg, life, col:'#8fffe0'}); } });
    if (g){ const k = 1-(t-25.68)/.44; X.gl.set(eye, aim, .85*k); X.gl2.set(eye, aim, Math.min(1, k*1.6)); X.pour('burn', 60, m => X.emit('end_rod', aim, {n:m, r:.2, sp:3.4, v:[-2,.8,-1], size:.17, life:.5, g:4, col:'#9fffe4'})); }
    // the end of its chain draws the sweep in dust
    if (t > 15.45 && t < 15.95 || t > 27.65 && t < 28.8){ const e = K.ready ? K.wpos('keystone') : kc, v = e.clone().sub(kc); v.y = 0; v.normalize(); X.pour('sw', 90, k => { for (let i=0;i<k;i++) X.emit('poof', kc.clone().addScaledVector(v, 1.8+Math.random()*2.6).setY(.15+Math.random()*.4), {...DUST, n:1, r:.2, v:[v.x*2,.5,v.z*2], sp:.6, size:.6, life:.8, op:.6}); }); }
    // small stones: they shake, rise and go into it
    X.pebbles.forEach((m, i) => { const d = m.userData, u = cl((t-d.t)/.6), s = m.scale.x; m.visible = u < 1; const j = seg(t,2.2,3)*.05*Math.abs(Math.sin(t*(29+i)+i)); m.position.set(lerp(d.x,(i%2 ? .5 : -.5),u*u), .1+j+Math.sin(u*2.2)*1.9*u, lerp(d.z,-4,u*u)); m.rotation.set(d.r+u*6, d.r*2, u*4); });
    // what it leaves
    X.key2.visible = t > 32.9; const ku = cl((t-32.9)/.5), up = seg(t,35.65,36.0), kr = V3(.85, .5+Math.sin(ku*Math.PI)*.9+Math.sin(t*2.6)*.07, 1.35); if (up > 0){ P.parts.left_arm.rotation.set(-2.85*up,0,.12*up); P.parts.head.rotation.x = -.35*up; P.g.updateMatrixWorld(true); kr.lerp(P.parts.left_arm.localToWorld(V3(0,-1.0,0)), up); } X.key2.position.copy(kr); X.key2.rotation.y = t*2.2; if (X.key2.visible) X.pour('k', up > 0 ? 14 : 6, n => X.emit('end_rod', X.key2.position, {n, r:.25, v:[0,.4,0], sp:.3, size:.1, life:.7, col:'#ffe9a8'}));
    if (t > 9 && t < 34 || t > 2) X.pour('fall', .8, () => sift(X, (Math.random()-.5)*14, (Math.random()-.5)*12, 3));
    X.hd = eye; X.k = kp.clone().add(V3(0,1.7,0)); X.kp = kp; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.mid = X.k.clone().lerp(X.pc, .5);
  },
  shots:[
    [0, {on:X => V3(.3,1.15,4), at:(X,t,u) => V3(1.9-u*.8,.95,-7.5+u*.5), fov:38, dof:.8, focus:(X,t) => X.pc.clone().lerp(V3(.3,.6,-4), seg(t,2,2.6))}],
    [3.3, {on:X => V3(.38,.5,-2.8), at:(X,t,u) => V3(1.5-u*.35,.42,-.55-u*.35), fov:40, fov2:36, dof:1.2, hand:.6}],
    [4.85, {on:(X,t) => V3(.2,lerp(.8,1.9,seg(t,5,7)),-3.6), at:(X,t,u) => V3(1.9-u*.3,.7,2.3+u*.3), fov:48, dof:.5}],
    [6.7, {on:X => V3(0,2.1,-4), at:(X,t,u) => V3(-3.0+u*.5,.8,-1.1), fov:50, dof:.8, hand:2}],
    [8.35, {on:(X,t) => V3(0,2.75,-3.7), at:(X,t,u) => V3(1.1-u*.6,.5,-.9+u*.35), fov:54, fov2:46, dof:.6}],
    [10.55, {on:X => V3(.1,1.15,4), at:(X,t,u) => V3(1.25,.4,-6+u*1.3), fov:50, dof:.18, focus:X => X.pc}],
    [12.2, {on:(X) => X.kp.clone().add(V3(.1,1.75,0)), at:(X,t,u) => V3(1.12,1.95,6.5-u*.25), fov:36, dof:.6}],
    [13.12, {on:X => X.mid, at:(X,t,u) => V3(7.6,1.05,1.5-u*.8), fov:46, dof:.4, follow:9}],
    [14.6, {on:X => X.k.clone().add(V3(0,.45,0)), at:(X,t,u) => V3(-2.9+u*.5,.55,.1), fov:56, dof:.9}],
    [15.36, {on:X => V3(1.3,.7,.1), at:(X,t,u) => V3(-3.0,4.5,5.2-u*.3), fov:52, dof:.2, hand:2}],
    [16.85, {on:X => X.hd, at:(X,t,u) => X.kp.clone().add(V3(1.0-u*.2,1.15,2.55-u*.35)), fov:40, fov2:34, dof:1.1, follow:4}],
    [17.95, {on:X => X.mid, at:(X,t,u) => V3(-4.4+u*.9,1.0,.7), fov:46, dof:.6, follow:7}],
    [19.8, {on:X => X.k.clone().add(V3(0,.7,0)), at:(X,t,u) => V3(-1.5,.5,.7+u*.5), fov:58, dof:.6, hand:3}],
    [21.15, {on:X => V3(.5,1.7,-1.4), at:(X,t,u) => V3(-3.7,.5,3.5), fov:58, dof:.3}],
    [22.08, {on:X => V3(1.0,1.5,-.6), at:(X,t,u) => V3(-.5-u*.4,.6,6.1+u*.4), fov:48, dof:.4, hand:2}],
    [24.1, {on:X => X.hd, at:(X,t,u) => X.kp.clone().add(V3(1.9-u*.5,1.6,2.2-u*.45)), fov:42, fov2:32, dof:1.2}],
    [25.05, {on:X => V3(6.15,1.6,3), at:(X,t,u) => V3(6.9+u*.15,1.95,10.1-u*.35), fov:52, dof:.4}],
    [26.75, {on:X => X.k.clone().add(V3(.3,-.1,0)), at:(X,t,u) => V3(4.5-u*.4,.45,1.5-u*.2), fov:50, dof:.6, hand:2}],
    [28.87, {on:X => X.hd.clone().lerp(X.pc,.35), at:(X,t,u) => V3(-.6-u*.2,1.0,3.3-u*.3), fov:48, dof:.7, follow:7}],
    [30.02, {on:(X,t) => V3(lerp(1.2,2.0,seg(t,31.5,32.2)),lerp(2,.9,seg(t,30.6,31.8)),-1), at:(X,t,u) => V3(3.2+u*.2,.4,3.7+u*.2), fov:54, hand:2, dof:.4}],
    [32.55, {on:X => X.hd.clone().add(V3(.25,.12,0)), at:(X,t,u) => { const f = X.K.fa+.62, d = 2.1-u*.3; return V3(X.hd.x+Math.sin(f)*d, .42, X.hd.z+Math.cos(f)*d); }, fov:44, dof:1.3, focus:X => X.hd}],
    [34.15, {on:X => V3(1.0,1.35,2.6), at:(X,t,u) => V3(1.0-u*.3,1.05+u*.1,-2.9+u*.8), fov:46, fov2:42, dof:.7, focus:X => X.pc}]].map(([t, q]) => [t, {a:[0,0,4], ...q}]),
  caps:[[.5,'Under the Chain Posts, something keeps the door.'],[5,''],[12.3,'It throws its chain where you stand. Step aside.'],[14.65,'It winds up, then sweeps all round. Get clear.'],[17,'After the sweep its Eye lies bare. Strike.'],[19.9,'Hurt, it fights harder.'],[21.25,'Get well back before the slam lands.'],[24.2,'Break its line of sight, or take the Glare.'],[26.9,'Badly hurt, it sweeps twice.'],[28.9,'The Eye again. Finish it.'],[30.4,''],[34.2,'Everyone who fought it gets a Trial Key.']],
  cues:[[2.2,X => { X.snd('threshold_keeper/crack',.5,.7); X.shake(.3); sift(X,1,-2,6); }],[3.45,X => X.snd('threshold_keeper/eye_opens')],[4.75,X => { X.snd('threshold_keeper/awaken'); X.shake(.8); sift(X,-2,-3,10); sift(X,3,-5,10); }],
    ...Object.entries(ASM).filter(([n]) => /foot|thigh|pelvis|chest|upper|hand|head/.test(n)).map(([n,a]) => { const big = /pelvis|chest|head/.test(n); return [a+AT, X => { X.snd('threshold_keeper/step', big ? 1 : .55, big ? .8 : 1.15 + a*.02); X.shake(big ? .9 : .35); const p = X.K.wpos(n); X.bits('end_stone_bricks', p, big ? 10 : 4, {sp:2.4}); X.emit('poof', /foot/.test(n) ? p.setY(.1) : p, {...DUST, n:big ? 16 : 7, r:.4, v:[0,.2,0], sp:big ? 2.2 : 1.3, size:.45, life:.9}); }]; }),
    [9.85,X => { X.snd('threshold_keeper/eye_opens',1,.8); X.flash(X.hd.clone().add(V3(0,0,.8)),'#7fffd8',.4,.7); X.shake(.5); }],
    [11.02,X => { X.snd('threshold_keeper/step'); X.shake(1); dust(X, X.K.wpos('foot_left').setY(.1), 14, 2.2, .45); X.bits('end_stone_bricks', X.K.wpos('foot_left').setY(.1), 5); }],[11.8,X => { X.snd('threshold_keeper/step',1,.94); X.shake(1); dust(X, X.K.wpos('foot_right').setY(.1), 14, 2.2, .45); }],
    [12.3,X => X.snd('threshold_keeper/pull')],[13.0,X => { X.shake(.5); X.snd('chainbound_crawler/clank',.8,.9); }],[13.25,X => { X.shake(.9); X.emit('crit', X.pc, {n:8, sp:2, v:[0,.8,0], size:.18, life:.4, g:5}); }],[13.85,X => { X.shake(.7); dust(X, V3(.35,.1,-.5), 14, 1.8, .4); }],
    [14.5,X => X.snd('threshold_keeper/sweep')],[15.72,X => { X.snd('threshold_keeper/slam',.5,1.3); X.shake(1.2); }],[16.1,X => { dust(X, X.kp.clone().setY(.15), 26, 7, .55); }],
    [16.95,X => { X.snd('threshold_keeper/crack'); X.shake(.8); dust(X, X.kp.clone().add(V3(0,.1,.5)), 18, 2.6, .5); }],[17.3,X => X.snd('threshold_keeper/eye_opens',.8,1.2)],
    ...[18.35,18.95,19.55].map((h,i) => [h, X => { X.snd('threshold_keeper/hurt',1,1+i*.05); X.shake(.7); X.emit('crit', X.hd, {n:16, sp:3.2, v:[0,1.2,0], size:.22, life:.5, g:5}); X.bits('end_stone_bricks', X.hd, 6, {sp:3}); X.flash(X.hd.clone().add(V3(0,0,.6)),'#d4e6ff',.35,.2); }]),
    [20.0,X => { X.snd('threshold_keeper/awaken',.9,1.15); X.shake(1.2); }],[20.6,X => { X.shake(1.6); X.bits('end_stone_bricks', X.k, 22, {sp:6, up:3}); X.bits('chain', X.k, 8, {sp:5, up:3}); dust(X, X.kp.clone().setY(.2), 30, 6, .6, .9); X.snd('threshold_keeper/crack',1,.8); sift(X,2,0,10); sift(X,-3,1,10); X.flash(X.k.clone().add(V3(0,.5,1)),'#c8dcff',.5,.5); }],
    [21.42,X => X.snd('threshold_keeper/raise')],[22.27,X => { X.snd('threshold_keeper/slam'); X.shake(2.4); X.flash(X.kp.clone().add(V3(0,.8,1.2)),'#fff0e0',.8,.45); X.bits('end_stone_bricks', X.kp.clone().add(V3(0,.2,.9)), 34, {sp:8, up:6}); X.emit('explosion', X.kp.clone().add(V3(0,.5,1)), {n:3, r:.8, v:[0,0,0], sp:.2, size:2.4, life:.45, op:.35, col:'#a8b8b0', fade:true}); dust(X, X.kp.clone().setY(.2), 44, 7.5, .8, 1); for (const [a,b] of [[2,2],[-3,0],[4,-1],[0,4]]) sift(X,a,b,12); }],
    [24.2,X => X.snd('threshold_keeper/glare')],[25.68,X => { X.snd('threshold_keeper/glare_miss'); X.shake(1.4); X.flash(V3(4.7,1.8,3.4),'#c4e4ff',.9,.5); X.bits('void_slate_bricks', V3(5.4,1.7,3.3), 20, {sp:5, up:3}); X.emit('poof', V3(5.4,1.6,3.3), {...DUST, n:20, r:.4, v:[0,.4,-1], sp:3, size:.5, life:1}); }],
    [26.4,X => { X.snd('threshold_keeper/step',.9); X.shake(.5); }],[26.8,X => { X.snd('threshold_keeper/step',.9,.94); X.shake(.5); }],[26.7,X => X.snd('threshold_keeper/sweep')],[27.9,X => X.snd('threshold_keeper/sweep',1,1.85)],...[27.9,28.55].map((h,i) => [h, X => { X.snd('threshold_keeper/slam',.5,1.3+i*.08); X.shake(1.1); dust(X, X.kp.clone().setY(.15), 16, 6, .5); }]),[29.02,X => { X.snd('threshold_keeper/crack',.9,1.05); X.shake(.7); dust(X, X.kp.clone().add(V3(.3,.1,.4)), 16, 2.4, .5); }],
    [29.73,X => { X.snd('threshold_keeper/hurt',1,.85); X.shake(1.8); X.emit('crit', X.hd, {n:34, sp:4.6, v:[0,1.4,0], size:.26, life:.7, g:5}); X.emit('end_rod', X.hd, {n:26, sp:4, v:[0,.6,0], size:.18, life:.8, g:2, col:'#8fffe0'}); X.flash(X.hd.clone().add(V3(.4,0,.6)),'#d4e2ff',.7,.4); X.bits('end_stone_bricks', X.hd, 14, {sp:4}); }],
    [DIE+.05,X => X.snd('threshold_keeper/death')],[DIE+.95,X => { X.shake(1); dust(X, X.kp.clone().add(V3(0,.1,.3)), 20, 3, .6); }],
    ...[['hand_left',1.1,.5],['forearm_right',1.5,.6],['upper_arm_right',1.75,.7],['chest',2.0,1.6],['pelvis',2.12,.9]].map(([n,a,k]) => [DIE+a, X => { X.shake(k); X.snd('threshold_keeper/step', Math.min(1,k), k > 1 ? .7 : 1.15); const p = X.K.wpos(n).setY(.15); dust(X, p, k > 1 ? 34 : 12, k > 1 ? 4.5 : 2.2, k > 1 ? .85 : .5, .8); X.bits('end_stone_bricks', p, k > 1 ? 24 : 7, {sp:k > 1 ? 5 : 3, up:3}); if (k > 1){ sift(X,-2,1,12); sift(X,3,0,12); X.snd('threshold_keeper/slam',.6,.8); } }]),
    [DIE+2.05,X => { X.snd('threshold_keeper/step',.8,1.3); X.shake(.5); }],[DIE+2.5,X => X.snd('threshold_keeper/step',.45,1.5)],[33.2,X => X.snd('threshold_keeper/crack',.35,1.4)]], more:[{
  // ---- the second part: its fist, a hit it feels, and what it does when you leave
  dur:23, uses:X => [X.K, X.P],
  set(X){ X.mend = X.lamp(V3(0,3,-4), '#8ff0d8', 0, 7); },
  upd(t, X, dt){ if (X.k3){ X.key.intensity = X.k3; X.sun.material.uniforms.o.value = .2; }
    const K = X.K, P = X.P, kp = glide([[0,0,-4],[3.1,0,-4],[5.2,.3,-.6],[14.6,.3,-.6],[18.4,0,-3.9],[30,0,-3.9]], t); X.links.forEach(m => m.visible = false); X.au?.forEach(f => f(0)); [X.key2, X.gl, X.gl2].forEach(m => m.visible = false);
    const PK = [[0,1.2,13],[2.9,.7,3.4],[5.3,.7,2.6],[6.0,.7,1.9],[6.2,.7,1.9],[6.62,.9,3.9],[7.6,.9,3.9],[8.3,.6,1.6],[8.9,.6,1.6],[9.3,.9,5.6],[10.5,.9,5.6],[11.2,1.9,1.1],[12.3,1.9,1.1],[13.0,1.0,4.2],[15.4,.2,15],[30,.2,15]], pp = glide(PK, t), home = t > 14.6;
    const want = t < 2.8 ? 0 : !home ? yaw(kp, pp) : t < 18.2 ? Math.PI + .08 : 0; K.fa = dt > 0 && K.fa !== undefined ? K.fa + Math.atan2(Math.sin(want-K.fa), Math.cos(want-K.fa))*(1-Math.exp(-dt*3.6)) : want; K.at(kp, K.fa);
    K.seq2([[0,'idle_scan',1.2],[2.7,'combat_stance'],[3.1,'stalk'],[5.2,'combat_stance'],[6.05,'punch'],[7.05,'combat_stance'],[8.55,'punch'],[9.55,'combat_stance'],[11.42,'hurt'],[11.95,'hurt'],[12.5,'combat_stance'],[14.6,'stride'],[18.4,'idle_keystone',1.6]], t, .2); K.hurt([11.42,11.95].some(h => t > h && t < h+.2) ? .62 : 0);
    const eye = K.ready ? K.bone('head').localToWorld(V3(0,2,-10)) : V3(0,3,-4), bk = X.rim.position, h = Math.hypot(bk.x, bk.z) || 1; X.eyeM.color.set('#5fffc8').multiplyScalar(1.2); X.glow.position.copy(eye).add(V3(Math.sin(K.fa),.1,Math.cos(K.fa)).multiplyScalar(.5)); X.glow.intensity = .32; X.lan.position.set(kp.x+bk.x/h*2.3, 3.6, kp.z+bk.z/h*2.3); X.lan.intensity = 1.25; X.torch.intensity = 1.5+Math.sin(t*11)*.1; X.mend.position.set(kp.x, 2.2, kp.z+1.6); X.mend.intensity = seg(t,18.8,19.4)*(1-seg(t,21.6,22.4))*(.45+.2*Math.sin(t*5));
    if (t > 18.8 && t < 21.8) X.pour('mend', 16, n => X.emit('end_rod', V3(kp.x,1.8,kp.z), {n, r:1.1, shell:true, v:[0,.8,0], sp:.15, size:.12, life:1, col:'#8fffe0'}));
    // the player: in, back from the first fist, caught by the second, two blows of his own, and out by the door
    go(P, PK, t, X, t < 2.2 || t > 12.6 ? null : kp); sway(P, t); P.look(t > 12.6 ? V3(0,1.6,20) : V3(kp.x, 2.8, kp.z)); P.g.visible = t < 15.6; P.hurt(t > 8.95 && t < 9.3 ? .7 : 0);
    if (t > 6.2 && t < 6.65) P.g.position.y += Math.sin((t-6.2)/.45*Math.PI)*.35; if (t > 8.95 && t < 9.95){ const u = cl((t-8.95)/.55), w = cl((t-9.5)/.45); if (u < 1) thrown(P, Math.sin(u*Math.PI)*1.1, -u*1.1, 1, t); else { P.g.rotation.x = -1.1*(1-ss(w)); P.g.position.y = .12*(1-ss(w)); } }
    P.swing(t, 11.29, 1.1); P.swing(t, 11.82, 1.1); X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.kc = kp.clone().add(V3(0,2.0,0)); X.kh = eye;
  },
  shots:[
    [0, {on:X => X.kc.clone().add(V3(0,.2,0)), at:(X,t,u) => V3(-2.6+u*.5,1.3,.6-u*.4), fov:50, fov2:44, focus:X => X.kh, dof:.6}],
    [2.75, {on:X => X.kc.clone().lerp(X.pc,.4), at:(X,t,u) => V3(5.8-u*.4,1.5,1.4), fov:54, follow:4, dof:.3}],
    [5.7, {on:X => X.kc.clone().lerp(X.pc,.5).add(V3(0,.1,0)), at:(X,t,u) => V3(-4.4,1.2,2.8-u*.3), fov:52, follow:5, dof:.3}],
    [8.35, {on:X => X.kc.clone().lerp(X.pc,.55), at:(X,t,u) => V3(5.3,1.3,2.9+u*.3), fov:66, follow:7, dof:.3, hand:2}],
    [11.0, {on:X => X.kc.clone().lerp(X.pc,.45), at:(X,t,u) => V3(-2.7,1.5,3.6), fov:52, follow:5, dof:.4}],
    [12.95, {on:X => V3(.2,1.6,3), at:(X,t,u) => V3(-2.6,3.0+u*.3,-7.6), fov:54, dof:.2, focus:X => X.pc}],
    [15.2, {on:X => X.kc, at:(X,t,u) => V3(4.6-u*.6,1.1,-.2-u*.4), fov:52, follow:3, dof:.3}],
    [18.7, {on:X => X.kc.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(-1.6-u*.3,1.0,1.4+u*1.2), fov:50, focus:X => X.kh, dof:.5}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.6,'Awake, it watches the door.'],[3.2,'It comes on slowly.'],[5.6,'The fist draws back first. So do you.'],[8.0,'Stay, and it lifts you off your feet.'],[10.8,'Plain hits hardly slow it. Wait for the Eye.'],[13.2,'Run, and it lets you go.'],[15.6,'It walks back to its post'],[18.9,'and mends.'],[22.4,'']],
  cues:[[.8,X => X.snd('threshold_keeper/ambient')],...[3.3,3.75,4.2,4.65,5.1].map(a => [a, X => { X.snd('threshold_keeper/step',.9); X.shake(.5); dust(X, V3(X.K.g.position.x,.1,X.K.g.position.z), 8, 1.8, .35); }]),[6.05,X => X.snd('threshold_keeper/raise',.6)],[6.45,X => { X.snd('threshold_keeper/attack',.6); X.shake(.6); dust(X, V3(.6,.1,1.4), 12, 2.2, .4); }],[8.55,X => X.snd('threshold_keeper/raise',.6)],
    [8.95,X => { X.snd('threshold_keeper/attack'); X.shake(1.8); X.emit('crit', X.pc, {n:14, sp:3, v:[0,1.6,.6], size:.24, life:.5, g:5}); dust(X, V3(.6,.1,1.6), 16, 2.6, .5); }],[9.5,X => { X.shake(.7); dust(X, V3(.9,.1,5.6), 14, 2, .4); }],...[11.42,11.95].map((a,i) => [a, X => { X.snd('threshold_keeper/hurt',.8,1-i*.06); X.shake(.5); const p = X.kc.clone().add(V3(.6,-.5,.7)); X.emit('crit', p, {n:9, sp:2.6, v:[.5,1.1,.4], size:.18, life:.45, g:5}); X.bits('end_stone_bricks', p, 5, {sp:2.6}); }]),
    ...[14.9,15.4,15.9,16.4,16.9,17.4,17.9].map(a => [a, X => { X.snd('threshold_keeper/step',.7); X.shake(.3); }]),[18.9,X => X.snd('threshold_keeper/ambient',.7)]]
  },{
  // ---- the third part: at its post again and awake, with nobody to fight. A Shellward greets it, a dragon goes over, an arrow lands (alive/Manners)
  dur:11.4, uses:X => [X.K],
  set(X){ X.Wa = X.mob('shellward'); X.Wa.still = true; X.Pw = X.player(); X.Dw = X.mob('wild-dragon', {s:.7}); const bx = window.WK.bx, N = X.Pw; X.bw = N.archer(true);
    X.aw = new TH.Group(); bx(X.aw,0,0,0,.05,.05,.8,'#8a6a44'); bx(X.aw,0,0,.43,.1,.1,.1,'#cfd6d8'); bx(X.aw,0,0,-.36,.16,.02,.14,'#eeeae0'); bx(X.aw,0,0,-.36,.02,.16,.14,'#eeeae0'); X.s.add(X.aw); X.k3 = X.key.intensity; X.dl3 = X.lamp(V3(), '#c9dcff', 0, 20); },
  upd(t, X, dt){
    const K = X.K, B = X.Wa, P = X.Pw, D = X.Dw, SV = window.TR.SV, kp = V3(0,0,-3.9), loosed = 8.55, hit = 8.95, A0 = V3(-.5,1.45,15.4), A1 = V3(5.7,2.1,-2.3); X.links.forEach(m => m.visible = false); X.au?.forEach(f => f(0)); [X.key2, X.gl, X.gl2].forEach(m => m.visible = false); X.mend.intensity = 0;
    const turn = (y0, y1, t0, d) => y0 + Math.atan2(Math.sin(y1-y0), Math.cos(y1-y0))*ss(cl((t-t0)/d)), h = hit+.2; K.fa = turn(0, yaw(kp, A1), h, .75); K.at(kp, K.fa); K.hurt(0);
    K.seq2([[0,'idle_guard',1,2],[3.9,'idle_scan',1,1.6],[5.85,'look_up'],[8.35,'idle_chains',1.2],[h,'perk'],[h+.62,'idle_guard',1,3]], t, .3);
    // the Shellward comes home from the chase, sits square to it and greets; it has no greeting to give back
    const bp = glide([[0,3.5,4.6],[1.35,2.5,1.4],[20,2.5,1.4]], t); B.at(bp, turn(turn(yaw(V3(3.5,0,4.6),V3(2.5,0,1.4)), yaw(bp,kp), 1.2, .35), yaw(bp,A1), h, .7)); B.seq2([[0,'walk'],[1.35,'idle'],[1.95,'greet'],[4.25,'idle',1,1],[5.75,'look_up',.95],[8.9,'idle'],[h+.02,'perk'],[h+1.4,'idle']], t, .16);
    // over the hole in the roof, and its shadow through the light
    D.g.visible = t > 4.8 && t < 8; D.way = SV.RAG; D.still = true; SV.fly(D, t, {id:'km', s:.7, K:[[4.6,-26,21,-17],[6.2,-4,17,-12.5],[7.7,16,21,-9]], st:[[4.6,'FLY']]}); SV.look(D, null); X.dl3.intensity = D.g.visible ? 2.2 : 0; X.dl3.position.copy(D.g.position).add(V3(1,-4,5)); const sh = ss(cl(1-Math.abs(t-6.1)/.7)); X.key.intensity = X.k3*(1-.6*sh); X.sun.material.uniforms.o.value = .2*(1-.75*sh);
    // the one who ran is down at the far end of the passage, sneaking, too far off to be seen
    P.at(-.75,0,15.9); P.walk(0,0); P.g.visible = t > 7.6 && t < 9.1; const aim = V3(5.6,2,-2.4), b = P.parts; P.face(aim); b.body.rotation.x = .5; b.body.position.y = 1.3; b.head.position.y = b.hat.position.y = 1.24; for (const n of ['right_arm','left_arm']) b[n].position.y = 1.175; for (const n of ['right_leg','left_leg']) b[n].position.z = -.25; const pull = seg(t,7.7,8.3)*(t < loosed ? 1 : 0); b.left_arm.rotation.set(-1.52,-.1,0); b.right_arm.rotation.set(-1.52,-.45-.12*pull,0); P.look(aim); X.bw.pull(pull);
    const fly = cl((t-loosed)/(hit-loosed)), dr = A1.clone().sub(A0).normalize(), a = X.aw; a.visible = t > 7.6; a.position.copy(A0).addScaledVector(dr, t < loosed ? .15-.28*pull : 0).lerp(A1, fly); a.rotation.set(-Math.asin(dr.y), Math.atan2(dr.x, dr.z), 0, 'YXZ'); if (t > hit) a.rotation.x += Math.sin((t-hit)*70)*.09*Math.exp(-(t-hit)*8);
    const eye = K.ready ? K.bone('head').localToWorld(V3(0,2,-10)) : V3(0,3,-4), bk = X.rim.position, hh = Math.hypot(bk.x, bk.z) || 1, f = V3(Math.sin(K.fa),0,Math.cos(K.fa)); X.eyeM.color.set('#5fffc8').multiplyScalar(1.2); X.glow.position.copy(eye).addScaledVector(f,.5).add(V3(0,.1,0)); X.glow.intensity = .32; X.lan.position.set(kp.x+bk.x/hh*2.3, 3.6, kp.z+bk.z/hh*2.3); X.lan.intensity = 1.25; X.torch.intensity = 1.5+Math.sin(t*11)*.1;
    X.kh = eye; X.wb = bp.clone().add(V3(0,.6,0)); X.we = B.ready ? B.wpos('eye') : X.wb; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.ap = a.position.clone();
  },
  shots:[
    [0, {on:X => X.wb.clone().lerp(X.kh,.5).add(V3(-.1,0,0)), at:(X,t,u) => V3(.7+u*.2,.85,6.1-u*.8), fov:46, follow:5, dof:.4, focus:(X,t) => X.wb}],
    [2.15, {on:X => X.wb.clone(), at:(X,t,u) => V3(1.05+u*.1,.95,-1.5+u*.15), fov:44, dof:.7, focus:X => X.we}],
    [3.85, {on:X => X.kh.clone().add(V3(0,-.35,0)), at:(X,t,u) => V3(1.3-u*.3,2.0,-.3-u*.3), fov:46, dof:.6}],
    [5.3, {on:X => V3(-.7,5.3,-4.2), at:(X,t,u) => V3(1.5-u*.2,.45,1.6), fov:62, dof:.1}],
    [7.65, {on:X => V3(-1.3,1.4,8.4), at:(X,t,u) => V3(1.15,1.75,18.1-u*.1), fov:52, dof:.5, focus:(X,t) => X.pc.clone().lerp(X.kh, seg(t,7.9,8.4))}],
    [8.84, {on:X => V3(5.5,2.05,-2.3), at:(X,t,u) => V3(4.3,2.2,.2), fov:46, dof:.8}],
    [9.35, {on:X => X.kh.clone().add(V3(.1,-.45,0)), at:(X,t,u) => V3(4.7-u*.5,2.1,-2.3-u*.1), fov:46, dof:.8, focus:X => X.kh}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.7,'Its Shellwards still greet it.'],[3.9,'It never greets them back.'],[5.6,'It looks up when a dragon goes over.'],[7.65,''],[9.35,'It turns to a noise near it.'],[11,'']],
  cues:[...[.15,.4,.65,.9,1.15].map((a,i) => [a, X => X.snd('shellward/step',.6,1.05+(i%2)*.08)]),[1.95,X => X.snd('shellward/ambient',.9)],...[2.45,2.8,3.2,3.5].map(a => [a, X => X.snd('shellward/fidget',.7)]),[5.75,X => X.snd('wild_dragon/flap',.6,.85)],[7.1,X => X.snd('wild_dragon/flap',.35,.85)],[8.95,X => { X.snd('threshold_keeper/glare_miss',.35,1.7); X.shake(.2); X.bits('void_slate_bricks', V3(5.75,2.1,-2.4), 6, {sp:1.8}); }],[9.3,X => { X.snd('threshold_keeper/step',.6,1.1); }],[9.75,X => X.snd('threshold_keeper/step',.6,1.02)]]
  },{
  // ---- the fourth part: who moves it (entity/KeeperCrew). Its limbs jerk each in its own time; hurt, one of them breaks out of an arm and runs for the nearest box
  dur:14.2, uses:X => [X.K, X.P, X.Wa],
  set(X){ X.Cr = [0,1].map(() => X.mob('shellless-shulker')); X.Cr.forEach(c => { c.still = true; c.g.visible = false; }); X.cl4 = X.lamp(V3(), '#e8dcff', 0, 8); holes(X); },
  upd(t, X, dt){
    const K = X.K, P = X.P, B = X.Wa, C = X.Cr[0], OUT = 6.4, RE = OUT + 1.7, kp = V3(0,0,-3.2), bx = V3(5.0,0,1.6); quietKeeper(X, K, kp, t); X.Cr[1].g.visible = false;
    const PK = [[0,-.2,9.5],[3.9,-.4,4.2],[4.6,-.5,-.9],[OUT+.1,-.5,-.9],[OUT+.5,-.6,-.5],[7.0,-.5,-.9],[8.0,-.5,-.9],[8.8,-1.5,3.0],[30,-1.5,3.0]], pp = glide(PK, t), want = t < 4 ? .12 : yaw(kp, pp); K.fa = dt > 0 && K.fa !== undefined ? K.fa + (want-K.fa)*(1-Math.exp(-dt*5)) : want; K.at(kp, K.fa);
    K.seq2([[0,'idle_guard'],[3.9,'combat_stance'],[OUT,'vulnerable'],[RE,'combat_stance']], t, .25); K.hurt([5.0,5.6,OUT,7.3].some(h => t > h && t < h+.2) ? .62 : 0);
    if (K.ready){ const jk = a => t > a && t < a+.55 ? CREW.shape((t-a)/.55) : 0, L = jk(.9) - jk(3.0) + .45*jk(4.4), R = -jk(1.7) + jk(3.2) - .45*jk(9.6), H = jk(2.4) + .45*jk(10.8);
      CREW.turn(K, 'upper_arm_left', -13*L, 0, -7*Math.abs(L)); CREW.turn(K, 'upper_arm_right', -11*R, 0, 6*Math.abs(R)); CREW.turn(K, 'waist', 0, 4*H, 2.5*H); CREW.slack(K, t-OUT, RE-OUT); K.g.updateMatrixWorld(true); }
    X.hole = t > OUT ? 1 : 0;
    // out of the arm, over the floor and in with the Shellward
    const a0 = kp.clone().add(V3(1.15,1.3,0)), a1 = V3(2.6,0,-2.7), KC = [[OUT+.62,a1.x,a1.z],[OUT+1.0,3.0,-2.4],[OUT+2.6,4.9,.55],[40,4.9,.55]], u = cl((t-OUT)/.62), cp = u < 1 ? a0.clone().lerp(a1, u).setY(1.3*(1-u*u) + .5*Math.sin(u*Math.PI)) : glide(KC, t), IN = OUT+2.75, w = cl((t-IN)/.35); if (w > 0){ cp.lerp(bx, w*.8); cp.y = .75*Math.sin(w*2.2); }
    C.g.visible = t > OUT && w < 1; C.at(cp, u < 1 ? yaw(a0, a1) : t < OUT+1.0 ? yaw(a1, V3(4.9,0,.55)) : yaw(V3(3,0,-2.4), V3(4.9,0,.55))); C.seq2([[OUT,'leap'],[OUT+.62,'land'],[OUT+.8,'run']], t, .12);
    B.g.visible = true; B.at(bx, yaw(bx, V3(3,0,-2.4))); B.seq2([[0,'idle'],[OUT+.2,'perk'],[IN-.5,'open',1.2],[IN+.35,'close'],[IN+1.05,'idle_rattle']], t, .2);
    go(P, PK, t, X, t > 3.5 ? kp : null); sway(P, t); P.look(t > OUT && t < 7 ? cp : kp.clone().add(V3(0,2.4,0))); for (const h of [5.0,5.6,OUT,7.3,7.8]) P.swing(t, h-.13, 1.1); P.hurt(0); P.g.visible = true;
    X.kc = kp.clone().add(V3(0,1.9,0)); X.cc = cp.clone().add(V3(0,.4,0)); X.bc = bx.clone().add(V3(0,.6,0)); X.pc = pp.clone().add(V3(0,1.1,0)); X.cl4.intensity = .5; X.cl4.position.set(1.6,2.6,.6);
  },
  shots:[
    [0, {on:X => X.kc.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(1.9-.5*u,1.2,.9-.2*u), fov:52, dof:.4}],
    [3.7, {on:X => X.kc.clone().lerp(X.pc,.45), at:(X,t,u) => V3(4.6-.3*u,1.5,1.0), fov:54, follow:5}],
    [6.25, {on:X => X.kc.clone().lerp(X.cc,.5).add(V3(0,-.2,0)), at:(X,t,u) => V3(3.6,1.4,2.4), fov:58, follow:8, hand:2}],
    [7.6, {on:X => X.kc.clone().lerp(X.pc,.3), at:(X,t,u) => V3(3.3-.3*u,1.3,.9), fov:56, dof:.3}],
    [8.55, {on:X => X.bc.clone().lerp(X.cc,.4), at:(X,t,u) => V3(2.6+.1*u,1.2,4.3), fov:48, follow:6, dof:.4}],
    [11.0, {on:X => X.kc.clone().add(V3(.7,-.1,0)), at:(X,t,u) => V3(3.6-.3*u,1.9,-1.9+.2*u), fov:40, dof:.4}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.6,'At rest its limbs twitch, each in its own time.'],[3.8,'Hurt it enough,'],[5.4,'and something breaks out of its arm.'],[7.0,'The arm hangs slack. Strike now.'],[9.3,'There is room for one more in a Shellward.'],[11.3,'The hole stays.'],[13.7,'']],
  cues:[...[.92,1.72,2.42,3.02].map((a,i) => [a, X => { X.snd('threshold_keeper/knock',.8,.9+i*.08); }]),...[5.0,5.6,7.3,7.8].map((a,i) => [a, X => { X.snd('threshold_keeper/hurt',.8,1-i*.04); X.shake(.4); X.emit('crit', V3(-.2,1.6,-2.4), {n:9, sp:2.6, v:[0,1.1,.4], size:.18, life:.45, g:5}); X.bits('end_stone_bricks', V3(-.2,1.6,-2.4), 5, {sp:2.6}); }]),
    [6.4,X => { X.snd('threshold_keeper/hurt',1,.7); X.snd('shellless_shulker/leave',1,.9); X.shake(1.3); X.bits('end_stone_bricks', V3(1.15,1.5,-3.1), 34, {sp:5, up:2.6}); X.emit('poof', V3(1.2,1.4,-3), {...DUST, n:18, r:.4, v:[1.6,.4,.4], sp:1.6, size:.6, life:.9, op:.6}); }],...[7.45,7.65,7.85,8.05,8.25,8.45,8.65,8.85].map((a,i) => [a, X => X.snd('shellless_shulker/step',.5,1+(i%2)*.08)]),
    [9.1,X => { X.snd('shellward/fidget',.9); X.snd('shellless_shulker/ambient',.7,1.1); }],[9.65,X => X.snd('threshold_keeper/knock',.6)],[10.85,X => X.snd('threshold_keeper/knock',.7,1.1)],[12.4,X => X.snd('threshold_keeper/ambient',.7)]]
  },{
  // ---- the last part: what climbs out of the rubble
  dur:8.6, uses:X => [X.K, X.P, ...X.Cr, X.cl4],
  upd(t, X, dt){
    const K = X.K, P = X.P, kp = V3(0,0,-3.2), T = [1.3,2.15], at = [[V3(.5,.55,-2.9), V3(1.7,0,-1.9), V3(4.6,0,1.6), 3.5], [V3(-.5,.55,-3.4), V3(-1.8,0,-3.0), V3(-4.7,0,.8), 3.9]], pp = V3(-.3,0,3.6); quietKeeper(X, K, kp, t); X.hole = 2; K.fa = 0; K.at(kp, 0); K.seq2([[0,'death',1,3.9]], t); K.hurt(0); X.eyeM.color.set('#0b1a16'); X.glow.intensity = 0;
    if (K.ready && X.wreck){ K.g.updateMatrixWorld(true); const j = T.map(a => t > a-.7 && t < a+.1 ? 1 : 0); loose(K, X.wreck, (n, p, q, L) => ({p:L.p.clone().add(V3(0, (n === 'chest' || n === 'waist' ? j[0] : n === 'pelvis' || n === 'thigh_right' ? j[1] : 0)*.05*Math.abs(Math.sin(t*34)), 0)), q:L.q})); K.g.updateMatrixWorld(true); }
    X.Cr.forEach((c, i) => { const [a, b, e, run] = at[i], u = cl((t-T[i])/.5), go0 = T[i]+.8, v = cl((t-go0)/(run-go0)), p = u < 1 ? a.clone().lerp(b, u).setY(a.y*(1-u*u) + .55*Math.sin(u*Math.PI)) : b.clone().lerp(e, v); c.g.visible = t > T[i]; c.at(p, u < 1 ? yaw(a, b) : v < 1 ? yaw(b, e) : yaw(b, e) + Math.atan2(Math.sin(yaw(e, pp)-yaw(b, e)), Math.cos(yaw(e, pp)-yaw(b, e)))*seg(t,run+.1,run+.5)); c.seq2([[T[i],'emerge',1.6],[T[i]+.5,'land'],[go0,'run'],[run,'idle_shiver'],[5.6+i*.3,'cower']], t, .15); });
    X.Wa.g.visible = false; P.at(pp.x, 0, pp.z, Math.PI); P.walk(0, 0); sway(P, t); P.look(t < 2.2 ? V3(0,.4,-3) : X.Cr[t < 5 ? 0 : 1].g.position.clone().add(V3(0,.4,0))); P.hurt(0); P.g.visible = true;
    X.kc = V3(0,.6,-3); X.pc = V3(pp.x,1.2,pp.z); X.c0 = X.Cr[0].g.position.clone().add(V3(0,.4,0)); X.c1 = X.Cr[1].g.position.clone().add(V3(0,.4,0)); X.cl4.intensity = .55; X.cl4.position.set(1.0,2.8,.4);
  },
  shots:[
    [0, {on:X => X.kc, at:(X,t,u) => V3(1.7-.3*u,.9,.6-.3*u), fov:52, dof:.4, hand:1.4}],
    [2.7, {on:X => X.c0.clone().lerp(X.pc,.2), at:(X,t,u) => V3(2.6,1.1,5.0), fov:56, follow:6}],
    [5.0, {on:X => X.c1.clone(), at:(X,t,u) => V3(-3.4+.1*u,.6,2.7), fov:42, dof:.6}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.4,'And when it has fallen,'],[1.5,'the last of them climb out of the rubble.'],[5.0,'They mean nobody harm.'],[8.1,'']],
  cues:[[.7,X => X.snd('threshold_keeper/knock',.8,1.1)],...[1.3,2.15].map((a,i) => [a, X => { const p = V3(i ? -.6 : .6,.7,i ? -3.3 : -2.8); X.snd('shellless_shulker/leave',.9,.95+i*.1); X.bits('end_stone_bricks', p, 14, {sp:3, up:2}); X.emit('poof', p, {...DUST, n:10, r:.35, v:[0,.6,0], sp:1.2, size:.5, life:.8, op:.5}); X.shake(.3); }]),[2.4,X => X.snd('shellless_shulker/ambient',.6,1.1)],...[2.3,2.5,2.7,2.9,3.1,3.3,3.5,3.7].map((a,i) => [a, X => X.snd('shellless_shulker/step',.5,1+(i%2)*.08)]),[5.8,X => X.snd('shellless_shulker/ambient',.8,1.2)]]
  }]});

// ---------- Shellward: a box by the door that opens an eye behind your back, creeps up, shoves, Glares; and what lives in it ----------
trailer('shellward', {...DUSK, title:'Shellward', dur:27, still:4.6, key:.5, expo:1.42, slow:[[9.68,9.9,.35]],
  set(X){ vaultHall(X); const a = {}; X.B = X.mob('shellward'); X.C = X.mob('shellward'); X.D = X.mob('shellward'); X.L = X.mob('shellless-shulker'); X.B.still = X.C.still = X.D.still = X.L.still = true; X.P = X.player(); X.sw = X.P.hold('sword', .05);
    X.torch = X.lamp(V3(0,2.4,9.6), '#ff9440', 1.5, 12); X.lan = X.lamp(V3(), '#a8b4ff', 1, 6.5); X.glow = X.lamp(V3(), '#a4ecdc', .2, 5); X.gl = X.beam('#5fffc8', .07); X.gl2 = X.beam('#eafff8', .028); X.sun = X.shaft(V3(-2.1,10.4,-6.8), V3(-.1,-.1,-4), 3, '#a9c9ff', .16); X.k0 = X.key.intensity; },
  upd(t, X, dt){
    lampsInShade(X); X.key.intensity = X.k0; X.sun.material.uniforms.o.value = .16; const B = X.B, P = X.P, BP = [[0,3,-7.6],[7.35,3,-7.6],[8.0,2.2,-6],[9.1,.75,-3.0],[10.9,.75,-3.0],[30,.75,-3.0]], bp = glide(BP, t);
    const PK = [[0,.2,14],[2.7,1.9,-5.8],[5.55,1.9,-5.8],[8.35,.35,-1.0],[9.66,.35,-1.0],[10.2,.1,3.0],[10.95,.1,3.0],[11.95,3.7,5.9],[12.6,7.6,6.5],[13.35,7.6,6.5],[14.0,5.2,2.6],[14.75,1.75,-1.75],[17.9,1.75,-1.75],[18.5,2.5,-.6],[21.75,2.5,-.6],[22.6,2.7,1.5],[23.6,2.5,2.1],[24.35,2.5,2.1],[25.45,.9,6.3],[30,.9,6.3]];
    const pp = glide(PK, t), door = V3(0,1,-12), box = bp.clone().add(V3(0,.6,0)), at = t < 2.4 ? null : t < 3.15 ? box : t < 4.93 ? door : t < 5.6 ? box : t < 8.85 ? null : t < 10.95 ? box : t < 12.5 ? null : t < 13.4 ? V3(2,0,0) : t < 20 ? box : t < 23.75 ? X.L.g.position : t < 24.4 ? X.C.g.position : t < 25.1 ? null : t < 26.05 ? X.D.g.position : X.C.g.position;
    go(P, PK, t, X, at); sway(P, t);
    const fb = t < 7.3 ? .15 : t < 8.4 ? yaw(V3(3,0,-7.6), V3(.75,0,-3)) : yaw(bp, t > 11.9 && t < 13.4 ? V3(5.6,0,3.8) : pp); B.fa = dt > 0 && B.fa !== undefined ? B.fa + Math.atan2(Math.sin(fb-B.fa), Math.cos(fb-B.fa))*(1-Math.exp(-dt*(t > 17.4 ? 0 : 7))) : fb; B.at(bp, B.fa);
    B.seq2([[0,'dormant'],[3.55,'idle_peek',1.35,.85],[4.9,'dormant'],[5.9,'wake',1.55],[7.35,'run'],[9.0,'bash_windup'],[9.51,'bash'],[10.2,'idle'],[10.55,'brace'],[10.85,'open'],[11.35,'charge',1.1],[12.6,'charge_hold'],[12.72,'fire'],[13.45,'open_idle'],[14.92,'hurt_open'],[15.3,'hurt_open'],[15.7,'close'],[16.4,'hurt_shut'],[16.8,'hurt_shut'],[17.2,'hurt_shut'],[17.55,'death']], t, t > 4.85 && t < 5.4 ? .07 : .12);
    if (t < 3.55 || t > 4.9 && t < 5.9) B.g.position.y = 0; const RED = [14.92,15.3,17.5]; B.hurt(RED.some(h => t > h && t < h+.18) ? .7 : 0); if (B.ready){ const lv = t > 19.95 ? 0 : 1, sf = B.bone('soft'); if (!lv) sf.scale.setScalar(1e-4); }
    const kick = t < 17.5 && [16.4,16.8,17.2].find(h => t > h && t < h+.2); if (kick) B.g.position.x += Math.sin((t-kick)*60)*.03;
    // the other two: one across the door, one by the way in
    const cp = glide([[0,-3,-7.6],[23.75,-3,-7.6],[26.2,-1,-2.6],[30,-1,-2.6]], t), dp = V3(5.2,0,-4.9); X.C.at(cp, t > 23.5 ? yaw(cp, pp) : .1); X.C.seq2([[0,'dormant'],[22.75,'wake',2.4],[23.7,'run'],[26.2,'idle']], t, .12); X.D.at(glide([[0,-3.2,8.7],[24.3,-3.2,8.7],[25.6,-.1,8.5],[30,-.1,8.5]], t), t < 24.3 ? Math.PI*.9 : t < 25.4 ? lerp(Math.PI*.9, 1.5, seg(t,24.3,24.5)) : lerp(1.5, 2.72, seg(t,25.4,25.7))); X.D.seq2([[0,'dormant'],[23.2,'wake',2.1],[24.3,'run'],[25.55,'open'],[26.3,'open_idle']], t, .12);
    // what lived in it
    const L = X.L, lp = glide([[0,.75,-3],[19.9,.75,-3],[20.7,1.25,-2.45],[21.55,1.25,-2.45],[22.05,2.5,-1.1],[22.5,2.55,-.2],[23.1,2.6,.55],[23.7,2.5,.95],[24.5,2.5,1.0],[25.8,1.2,4.8],[30,1.2,4.8]], t); L.g.visible = t > 19.9; L.at(lp, yaw(lp, pp)); L.seq2([[0,'idle'],[19.9,'emerge'],[20.95,'leap_windup'],[21.45,'leap',1.6],[22.15,'run'],[23.65,'bite',1],[24.2,'bite',1],[24.6,'run'],[25.8,'idle_look']], t, .12); { const u = (t-19.9)/.7; if (u > 0 && u < 1) L.g.position.y = .35*(1-u*u)+Math.sin(u*Math.PI)*.25; const w = (t-21.55)/.5; if (w > 0 && w < 1) L.g.position.y = Math.sin(w*Math.PI)*.75; }
    // the player: a look, a shrug, a flight
    P.hurt(t > 9.66 && t < 9.95 || t > 22.0 && t < 22.2 ? .7 : 0); const lk = t < 2 ? V3(0,2,-11) : at || (t > 5.6 && t < 8.85 ? null : box); if (lk) P.look(lk.clone().add(V3(0, lk === box ? 0 : .2, 0))); else P.parts.head.rotation.set(.05, Math.sin(t*2.2)*.5, 0);
    if (t > 2.75 && t < 3.15){ const k = Math.sin((t-2.75)/.4*Math.PI); P.g.rotation.x = .28*k; P.parts.right_arm.rotation.x = -.5-.5*k; }
    if (t > 5.0 && t < 5.7) P.parts.head.rotation.z = .3*seg(t,5.1,5.3)*(1-seg(t,5.5,5.7));
    if (t > 9.66 && t < 11){ const u = cl((t-9.66)/.54), w = cl((t-10.2)/.65); if (u < 1){ thrown(P, Math.sin(u*Math.PI)*.42, -u*1.45, 1, t); P.parts.right_leg.rotation.x = -.9; P.parts.left_leg.rotation.x = -.5; } else { const a = -1.45*(1-ss(w)); P.g.rotation.x = a; P.g.position.y = .16*(1-ss(w)); P.parts.right_leg.rotation.x = -1.2*Math.sin(w*Math.PI); P.parts.left_leg.rotation.x = -.8*Math.sin(w*Math.PI); P.parts.right_arm.rotation.x = .7*(1-w); P.parts.left_arm.rotation.x = .9*(1-w); } }
    if (t > 12.4 && t < 13.4) P.g.rotation.x = -.08;
    for (const h of [14.92,15.3,16.4,16.8,17.2]) P.swing(t, h-.13, 1.05); if (t > 16.42 && t < 16.75) P.g.rotation.x = -.14*Math.sin((t-16.42)/.33*Math.PI);
    if (t > 21.95 && t < 22.5) P.g.rotation.x = -.35*Math.sin((t-21.95)/.55*Math.PI); if (t > 25.45){ P.parts.right_arm.rotation.x = -.6; P.parts.left_arm.rotation.x = -.5; }
    // its Glare
    const e = B.ready ? B.wpos('eye') : box, aim = V3(5.45,1.25,3.8), ch = seg(t,11.4,12.65)*(t < 12.72 ? 1 : 0); X.gl.visible = X.gl2.visible = false;
    if (t > 11.45 && t < 12.72){ const tip = e.clone().lerp(t < 12.3 ? P.g.position.clone().add(V3(0,1,0)) : aim, seg(t,11.45,12.65)); X.gl2.set(e.clone().lerp(tip,.12), tip, .06+.2*ch); X.pour('gl', 60, k => { for (let i=0;i<k;i++) X.emit('end_rod', e.clone().lerp(tip, Math.random()), {n:1, r:.03, v:[0,0,0], sp:.08, size:.09, life:.3, col:'#8fffe0'}); }); X.pour('ch', 30, k => X.emit('end_rod', e, {n:k, r:.7, shell:true, v:[0,0,0], sp:-1.5, size:.06, life:.4, col:'#7fffd8'})); }
    if (t > 12.74 && t < 13.12){ const k = 1-(t-12.74)/.38; X.gl.set(e, aim, .85*k); X.gl2.set(e, aim, Math.min(1, k*1.6)); X.pour('burn', 50, m => X.emit('end_rod', aim, {n:m, r:.15, sp:2.4, v:[-1.6,.6,-1.4], size:.14, life:.45, g:4, col:'#9fffe4'})); }
    X.glow.position.copy(e).add(V3(Math.sin(B.fa)*.35,.15,Math.cos(B.fa)*.35)); X.glow.intensity = t > 18 ? .02 : t < 3.6 ? .05 : .2+ch*.7;
    const foc = t < 7 ? V3(3,0,-7.6) : t < 9.7 ? bp : t > 25.2 ? pp : t > 22.55 ? V3(-3,0,-7.6) : bp.clone().lerp(pp, .35), bk = X.rim.position, h = Math.hypot(bk.x, bk.z) || 1; X.lan.position.set(cl(foc.x+bk.x/h*1.9,-10,10), 2.7, cl(foc.z+bk.z/h*1.9,-9.8,10)); X.torch.intensity = 1.5+Math.sin(t*11)*.1+Math.sin(t*17.3)*.08;
    X.b = box; X.e = e; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.mid = X.b.clone().lerp(X.pc,.5); X.l = lp.clone().add(V3(0,.35,0)); X.c = cp.clone().add(V3(0,.6,0));
  },
  shots:[
    [0, {on:X => V3(1.2,1.05,0), at:(X,t,u) => V3(3.9-u*.2,1.0,-9.55), fov:42, dof:.9, focus:(X,t) => X.pc.clone().lerp(X.b, seg(t,.9,1.6)*(1-seg(t,2,2.4)))}],
    [2.45, {on:X => V3(2.3,.95,-6.65), at:(X,t,u) => V3(-.9+u*.3,1.5,-7.1), fov:44, dof:.5}],
    [3.75, {on:X => X.b.clone().add(V3(-.15,.08,0)), at:(X,t,u) => V3(2.75-u*.15,.72,-5.75-u*.25), fov:44, fov2:38, dof:1.2, hand:.5}],
    [4.93, {on:X => V3(2.35,1.05,-6.6), at:(X,t,u) => V3(4.8,.55,-4.6), fov:46, dof:.4}],
    [5.95, {on:(X,t) => V3(1.75,.85,-5), at:(X,t,u) => V3(1.9,.75,1.6-u*.3), fov:38, dof:.35, focus:(X,t) => X.pc.clone().lerp(X.b, seg(t,6.4,6.8))}],
    [7.85, {on:X => X.b.clone().add(V3(0,-.05,0)), at:(X,t,u) => X.b.clone().add(V3(-2.0,-.2,1.35)), fov:46, dof:.8, follow:9, hand:2}],
    [8.8, {on:X => V3(.5,.95,-2), at:(X,t,u) => V3(-2.8+u*.2,.8,-1.5), fov:46, dof:.5}],
    [9.6, {on:X => V3(.55,1.0,-.6), at:(X,t,u) => V3(2.7,.75,5.3), fov:54, dof:.4, hand:2}],
    [10.75, {on:X => X.b.clone().add(V3(0,.35,0)), at:(X,t,u) => V3(1.3-u*.15,.85,-1.0-u*.35), fov:46, fov2:38, dof:1.1}],
    [12.05, {on:X => V3(3.3,.95,1.2), at:(X,t,u) => V3(-1.35-u*.1,2.05,-4.9), fov:48, dof:.2}],
    [13.5, {on:X => X.mid.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(-1.3+u*.5,.7,-.4+u*.3), fov:50, dof:.5, follow:8}],
    [15.62, {on:X => X.b.clone().add(V3(.35,.2,.3)), at:(X,t,u) => V3(2.9,1.0,-4.6-u*.1), fov:50, dof:.6, hand:2}],
    [17.5, {on:X => X.b.clone().add(V3(0,-.2,0)), at:(X,t,u) => V3(-.55+u*.2,.4,-1.25+u*.1), fov:50, fov2:44, dof:1}],
    [19.6, {on:(X,t) => V3(lerp(.85,1.1,seg(t,20,20.8)),.5,-2.7), at:(X,t,u) => V3(1.2-u*.1,.5,-.2-u*.12), fov:40, dof:1.1, focus:X => X.l}],
    [21.5, {on:X => X.l.clone().lerp(X.pc,.5), at:(X,t,u) => V3(5.0,.7,-1.6), fov:46, dof:.5, hand:2}],
    [22.55, {on:X => V3(-3,.6,-7.6), at:(X,t,u) => V3(-1.9-u*.2,.55,-5.9), fov:44, fov2:38, dof:1.2}],
    [23.5, {on:X => V3(.3,1.0,3), at:(X,t,u) => V3(-3.1+u*.9,1.5+u*.1,-9.5+u*5.6), fov:40, fov2:28, dof:.4, focus:X => X.pc}]].map(([t, q]) => [t, {a:[0,0,4], ...q}]),
  caps:[[.5,'A box by the door.'],[3.8,''],[6.4,'It was not a box.'],[9.7,'Up close, it shoves.'],[11,'Lid up, it charges a small Glare.'],[12.3,'Put a pillar in between.'],[14.1,'Open, it can be hurt.'],[15.8,'Shut, it hardly feels a thing.'],[17.6,''],[20.1,'Half the time, what lived inside comes out.'],[22.7,'A hall can hold three.']],
  cues:[[3.75,X => X.snd('shellward/ambient',.6)],[4.92,X => { X.snd('shellward/close',.6,1.25); X.shake(.35); X.emit('poof', X.b, {...DUST, n:6, r:.4, sp:.7, size:.2, life:.5}); }],[6.05,X => X.snd('shellward/ambient')],[6.65,X => { X.snd('shellward/step',.8); X.bits('end_stone_bricks', low(X.B,.3), 6, {sp:1.6}); dust(X, low(X.B,.1), 8, 1.3, .3); }],...[7.45,7.68,7.9,8.12,8.34,8.56,8.78,8.98].map((t,i) => [t, X => { X.snd('shellward/step',.6,1.1+(i%2)*.08); X.emit('poof', low(X.B,.05), {...DUST, n:2, flat:true, r:.4, v:[0,.2,0], sp:.6, size:.18, life:.5}); }]),
    [9.02,X => X.snd('shellward/rear')],[9.51,X => X.snd('shellward/lunge')],[9.66,X => { X.snd('shellward/bash'); X.shake(1.4); X.emit('crit', X.pc.clone().add(V3(0,-.4,0)), {n:12, sp:3, v:[0,1,1], size:.22, life:.5, g:5}); dust(X, X.b.clone().setY(.1), 12, 2.4, .4); }],[10.2,X => { X.shake(.9); dust(X, V3(.1,.1,3.6), 18, 2.2, .45); }],
    [10.55,X => X.snd('shellward/step',.7,.8)],[10.95,X => { X.snd('shellward/open'); X.shake(.4); X.emit('poof', X.b.clone().add(V3(0,.4,0)), {...DUST, n:8, r:.4, sp:1, size:.25, life:.6}); }],[11.35,X => X.snd('shellward/glare')],[12.74,X => { X.snd('shellward/glare_miss'); X.shake(.8); X.bits('void_slate_bricks', V3(5.3,1.3,3.7), 12, {sp:3.5}); X.emit('poof', V3(5.3,1.2,3.6), {...DUST, n:12, r:.3, sp:1.8, size:.4, life:.9}); X.flash(V3(4.8,1.4,3.3),'#c4e4ff',.7,.4); }],
    ...[14.92,15.3].map((h,i) => [h, X => { X.snd('shellward/hurt',1,1+i*.08); X.shake(.45); X.emit('crit', X.e, {n:12, sp:2.6, v:[0,1.2,0], size:.18, life:.5, g:5}); }]),[15.98,X => { X.snd('shellward/close'); X.shake(.6); X.emit('poof', X.b.clone().add(V3(0,.3,0)), {...DUST, n:10, r:.5, sp:1.2, size:.25, life:.6}); }],
    ...[16.4,16.8,17.2].map((h,i) => [h, X => { X.snd('shellward/hurt_shut',1,1-i*.06); X.shake(.5); X.emit('flame', X.b.clone().add(V3(.4,.4,.45)), {n:9, sp:2.6, v:[.6,1.2,.6], size:.1, life:.35, g:6, col:'#ffe2a0'}); X.bits('end_stone_bricks', X.b.clone().add(V3(.3,.4,.3)), 2+i*2, {sp:2.6}); }]),
    [17.55,X => { X.snd('shellward/death'); X.shake(.5); }],[18.3,X => { X.shake(.7); X.bits('end_stone_bricks', low(X.B,.4), 18, {sp:3.2}); dust(X, low(X.B,.1), 20, 2.6, .45); }],[19.0,X => { X.shake(.4); X.snd('shellward/step',.7,.75); dust(X, low(X.B,.1), 8, 1.4, .3); }],
    [19.95,X => { X.snd('shellless_shulker/leave'); X.emit('poof', low(X.B,.5), {...DUST, n:8, r:.3, sp:1, size:.22, life:.5}); }],[20.95,X => X.snd('shellless_shulker/ambient')],[20.95,X => X.snd('shellless_shulker/windup',.8)],[21.45,X => X.snd('shellless_shulker/leap')],[22.02,X => { X.shake(.7); X.emit('crit', X.pc.clone().add(V3(0,-.3,0)), {n:8, sp:2, v:[0,1,0], size:.16, life:.4, g:5}); }],
    [22.75,X => X.snd('shellward/ambient')],[23.3,X => { X.snd('shellward/step',.9); X.bits('end_stone_bricks', X.c, 6, {sp:1.6}); }],...[23.8,24.02,24.24,24.46,24.68,24.9,25.12,25.34].map(t => [t, X => X.snd('shellward/step',.55,1.12)]),[25.65,X => { X.snd('shellward/open'); X.shake(.3); }]], more:[{
  // ---- the second part: a shove that misses, and the way back to its post
  dur:20, uses:X => [X.B, X.P],
  upd(t, X, dt){
    X.key.intensity = X.k0; X.sun.material.uniforms.o.value = .16; const B = X.B, P = X.P, bp = glide([[0,.4,-4],[1.7,.4,-1.4],[2.85,.4,-1.4],[3.1,.4,-.2],[6.6,.4,-.2],[8.2,.4,-.2],[13.0,3,-7.4],[30,3,-7.4]], t); X.gl.visible = X.gl2.visible = false; if (B.ready) B.bone('soft').visible = true;
    const PK = [[0,.4,1.6],[2.75,.4,1.4],[3.1,2.0,1.3],[3.9,2.0,1.3],[4.3,1.55,.6],[5.2,1.55,.6],[5.8,2.2,2.2],[8.4,.2,15],[30,.2,15]], pp = glide(PK, t), want = t < 3.0 ? 0 : t < 3.9 ? 0 : t < 6.4 ? yaw(bp, pp) : t < 8.3 ? .2 + Math.sin((t-6.4)*1.7)*.7 : t < 12.7 ? Math.atan2(2.6,-7.2) : .12; B.fa = dt > 0 && B.fa !== undefined ? B.fa + Math.atan2(Math.sin(want-B.fa), Math.cos(want-B.fa))*(1-Math.exp(-dt*6)) : want; B.at(bp, B.fa);
    B.seq2([[0,'run'],[1.75,'bash_windup',2],[2.8,'bash_miss'],[4.0,'idle_rattle',1.3],[4.45,'hurt_shut'],[4.95,'hurt_shut'],[5.4,'idle_peek',1.2],[8.2,'walk'],[13.0,'idle_shift',1.3],[15.2,'settle'],[17.0,'dormant']], t, .14); const kick = [4.45,4.95].find(h => t > h && t < h+.2); if (kick) B.g.position.x += Math.sin((t-kick)*60)*.03;
    go(P, PK, t, X, t < 5.3 ? bp : null); sway(P, t); P.g.visible = t < 8.8; P.look(t < 5.3 ? bp.clone().add(V3(0,.6,0)) : V3(0,1.6,20)); if (t > 2.75 && t < 3.15){ const k = Math.sin((t-2.75)/.4*Math.PI); P.g.position.y = k*.25; P.g.rotation.z = -.18*k; } P.swing(t, 4.32, 1.05); P.swing(t, 4.82, 1.05);
    const e = B.ready ? B.wpos('eye') : bp; X.glow.position.copy(e).add(V3(Math.sin(B.fa)*.35,.15,Math.cos(B.fa)*.35)); X.glow.intensity = t > 15.6 ? .05 : .22; const bk = X.rim.position, h = Math.hypot(bk.x, bk.z) || 1; X.lan.position.set(cl(bp.x+bk.x/h*1.9,-10,10), 2.7, cl(bp.z+bk.z/h*1.9,-9.8,10)); X.torch.intensity = 1.5+Math.sin(t*11)*.1; X.b = bp.clone().add(V3(0,.6,0)); X.e = e; X.pc = P.g.position.clone().add(V3(0,1.1,0));
  },
  shots:[
    [0, {on:X => X.b.clone().lerp(X.pc,.5), at:(X,t,u) => V3(-3.9+u*.3,.9,.9), fov:58, follow:5, dof:.4}],
    [2.6, {on:X => X.b.clone().lerp(X.pc,.5), at:(X,t,u) => V3(-1.9,.8,3.9), fov:54, follow:5, dof:.5}],
    [5.3, {on:X => X.b.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(1.5-u*.3,.7,2.4-u*.3), fov:44, dof:1, focus:X => X.e}],
    [8.15, {on:X => X.b, at:(X,t,u) => X.b.clone().add(V3(2.0,.1,1.0+u*.6)), fov:46, follow:6, dof:.6}],
    [10.6, {on:X => X.b, at:(X,t,u) => V3(4.6,.8,-3.4-u*.3), fov:48, follow:4, dof:.5}],
    [13.2, {on:X => X.b.clone().add(V3(0,-.05,0)), at:(X,t,u) => V3(2.2+u*.2,.75,-4.6+u*.5), fov:42, dof:.9}],
    [17.2, {on:X => V3(2.2,.9,-7), at:(X,t,u) => V3(.2-u*.4,1.2,-1.6+u*.8), fov:42, dof:.4, focus:X => X.b}]].map(([t, q]) => [t, {a:[0,0,4], ...q}]),
  caps:[[.6,'It draws back before it shoves.'],[2.5,'Step aside, and it goes wide.'],[4.3,'Still shut, though.'],[5.8,'Leave the hall, and it looks about for you.'],[8.6,'Then it walks home,'],[13.2,'turns round,'],[15.4,'and is a box again.'],[19.4,'']],
  cues:[...[.2,.45,.7,.95,1.2,1.45].map((a,i) => [a, X => X.snd('shellward/step',.6,1.1+(i%2)*.08)]),[1.77,X => X.snd('shellward/rear')],[2.75,X => X.snd('shellward/lunge')],[3.05,X => { X.shake(.7); dust(X, low(X.B,.1), 14, 2.2, .4); }],...[4.45,4.95].map((h,i) => [h, X => { X.snd('shellward/hurt_shut',1,1-i*.06); X.shake(.5); X.emit('flame', X.b.clone().add(V3(.4,.4,.35)), {n:9, sp:2.6, v:[.6,1.2,.6], size:.1, life:.35, g:6, col:'#ffe2a0'}); }]),[6.3,X => X.snd('shellward/ambient',.8)],
    ...Array.from({length:12}, (_, i) => [8.4+i*.38, X => X.snd('shellward/step',.5,1+(i%2)*.08)]),[13.4,X => X.snd('shellward/ambient',.6)],[16.6,X => { X.snd('shellward/close',.8,.9); X.shake(.4); dust(X, low(X.B,.1), 12, 1.6, .35); }]]
},{
  // ---- the third part: asleep, but not still; and what two do that have nothing to fight
  dur:16.9, dips:[9.9], uses:X => [X.B, X.C, X.P],
  set(X){ X.W3 = X.mob('wild-dragon', {s:.6}); X.W3.still = true; },
  upd(t, X, dt){
    const B = X.B, C = X.C, P = X.P, W = X.W3, up = t > 9.9; X.gl.visible = X.gl2.visible = false; if (B.ready) B.bone('soft').visible = true; B.hurt(0); X.D.g.visible = false;
    const b = up ? V3(1.1,0,-6.3) : V3(3,0,-7.6), c = up ? V3(-1.3,0,-5.5) : V3(-3,0,-7.6), nz = V3(0,0,9), ty = (p, q, base) => { const e = seg(t,9.5,9.9), f = seg(t,15.45,16); const y1 = yaw(p,q); return lerp(base + (y1-base)*e, yaw(p,nz), f); };
    B.at(b, up ? ty(b, c, -.5) : .12); C.at(c, up ? ty(c, b, .9) : .1);
    B.seq2([[0,'dormant_knock',1,2.95],[2,'dormant'],[4.1,'dormant_peek',1.9,1],[7.3,'dormant'],[7.5,'stir'],[9.9,'idle'],[10.1,'greet'],[12.4,'idle'],[12.7,'look_up',1.15],[15.42,'perk']], t, t > 9.8 && t < 10 ? .01 : .14);
    C.seq2([[0,'dormant'],[2,'dormant_turn',1.25,2],[4.1,'dormant'],[7.55,'stir'],[9.9,'idle'],[10.8,'greet'],[13.1,'look_up',1.25],[15.5,'perk']], t, t > 9.8 && t < 10 ? .01 : .14); if (!up) B.g.position.y = C.g.position.y = 0;
    // somebody trots in, hops down, and stands very still
    const PK = [[0,.3,14.5],[5.65,.3,14.5],[7.25,.35,3.3],[8.9,.35,3.3],[9.9,.4,4.6],[30,.4,4.6]], pp = go(P, PK, t, X, t > 7.15 ? V3(0,0,-7.6) : null); sway(P, t); P.g.visible = t > 5.4 && t < 9.9; if (t > 6.7 && t < 7.15) P.g.position.y = Math.sin((t-6.7)/.45*Math.PI)*.9; P.look(V3(t < 8.6 ? 1.6 : -.6,.7,-7.6));
    // over the hole in the roof
    const u = (t-12.25)/2; W.g.visible = t > 12 && t < 14.4; W.at(V3(lerp(-15,12,u), 18.5, -6.6+u*1.2), Math.PI/2-.05); W.seq2([[0,'glide']], t); const sh = Math.max(0, 1-Math.abs(t-13.65)/.6); X.key.intensity = X.k0*(1-.7*ss(sh)); X.sun.material.uniforms.o.value = .16*(1-.75*ss(sh));
    const e = B.ready ? B.wpos('eye') : b; X.glow.position.copy(e).add(V3(0,.15,.35)); X.glow.intensity = up ? .22 : .06; X.b = b.clone().add(V3(0,.55,0)); X.c = c.clone().add(V3(0,.55,0)); X.e = e; X.pc = pp.clone().add(V3(0,1.1,0)); X.w = W.g.position.clone(); X.torch.intensity = 1.5+Math.sin(t*11)*.1;
    const foc = up ? V3(0,0,-6) : t < 2 || t > 4.1 ? b : c, bk = X.rim.position, h = Math.hypot(bk.x, bk.z) || 1; X.lan.position.set(cl(foc.x+bk.x/h*1.9,-10,10), 2.7, cl(foc.z+bk.z/h*1.9,-9.8,10));
  },
  shots:[
    [0, {on:X => X.b.clone().add(V3(-.2,-.05,0)), at:(X,t,u) => V3(4.75-u*.2,.85,-5.35), fov:44, dof:.9}],
    [2, {on:X => X.c.clone().add(V3(0,-.1,0)), at:(X,t,u) => V3(-2.35-u*.4,.5,-5.6), fov:44, dof:1}],
    [4.1, {on:X => X.b.clone().add(V3(0,-.04,0)), at:(X,t,u) => V3(2.7+u*.25,.72,-5.75-u*.2), fov:42, fov2:36, dof:1.1, hand:.5, focus:X => X.e}],
    [6.3, {on:X => V3(1.2,.95,0), at:(X,t,u) => V3(3.7-u*.25,1.6,-9.9), fov:40, dof:.35, focus:X => X.pc}],
    [7.4, {on:X => V3(1.85,.62,-7.6), at:(X,t,u) => V3(4.75-u*.1,1.0,-5.9+u*.15), fov:48, dof:.4, focus:X => X.b}],
    [9.9, {on:X => X.b.clone().lerp(X.c,.5).add(V3(-.05,0,0)), at:(X,t,u) => V3(.7-u*.3,.85,-2.2-u*.2), fov:46, dof:.5}],
    [12.75, {on:X => V3(-1.6,10,-6), at:(X,t,u) => V3(-.1,.35,-6.6), fov:56, dof:0}],
    [13.7, {on:X => X.b.clone().lerp(X.c,.55).add(V3(0,.05,0)), at:(X,t,u) => V3(-.5+u*.2,.75,-2.3), fov:44, dof:.5}]].map(([t, q]) => [t, {a:[0,0,4], ...q}]),
  caps:[[.4,'Asleep, it is not quite still.'],[4.3,'Now and then it has a look.'],[7.25,'A noise, and the lids start up.'],[8.6,'Come no closer, and they sleep on.'],[9.9,''],[10.2,'Awake, they greet their own,'],[12.75,'and look up at what goes over.'],[15.45,'A noise turns them both.'],[16.7,'']],
  cues:[...[.95,1.35].map((a,i) => [a, X => { X.snd('shellward/fidget',1,1-i*.08); X.shake(.12); X.emit('poof', X.b.clone().add(V3(0,.1,.45)), {...DUST, n:3, r:.3, sp:.4, size:.13, life:.5}); }]),[2.5,X => X.snd('shellward/shift')],[3.1,X => { X.snd('shellward/shift',.8,.9); X.emit('poof', low(X.C,.05), {...DUST, n:4, r:.5, sp:.4, size:.15, life:.6}); }],
    ...[5.75,6,6.25,6.5].map(a => [a, X => X.snd('the_first/step',.4,1.4)]),[7.15,X => { X.snd('the_first/step',.9,.9); dust(X, X.pc.clone().setY(.1), 10, 1.5, .3); }],[7.62,X => { X.snd('shellward/fidget'); X.shake(.15); }],[9.52,X => X.snd('shellward/fidget',.8,.85)],
    [10.15,X => X.snd('shellward/ambient',.8)],...[10.65,10.95,11.35,11.65].map(a => [a, X => X.snd('shellward/fidget',.8,a > 11.4 ? 1.12 : 1)]),[15.4,X => { X.shake(.5); sift(X,-.6,-5.4,8); X.snd('shellward/step',.8,.9); }]]
  }]});

// ---------- Chainbound Crawler: hatches from its cocoon, turns an arrow, lashes, hauls ----------
trailer('chainbound-crawler', {...HALL, title:'Chainbound Crawler', dur:26, still:11.0, haze:'#161f38', hazeK:.55, fog:[9,34], amb:.42, ambCol:'#c0b4f0', skyCol:'#9a94dc', bounce:'#40354a', key:.34, keyCol:'#f0dcff', keyAt:[3,15,4], rim:.7, rimCol:'#bcc4ff', fill:.2, tint:'#fff4ea', bloom:1.05, slow:[[9.12,9.24,.3],[14.0,14.14,.3]],
  set(X){ hall(X, 11, 9);
    // close the hall in: a wall and pillars behind the camera, and a roof with one opening over the floor
    for (let x=-11;x<=11;x++) for (let y=1;y<=9;y++) X.put(x, y, 9, y % 4 === 0 ? 'chiseled_end_stone_bricks' : SET.vein(x, y, 17, 2) < .16 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); for (const x of [-11,11]) for (let z=2;z<=8;z++) for (let y=1;y<=9;y++) X.put(x, y, z, SET.vein(z, y, 18, 2) < .2 ? 'cracked_end_stone_bricks' : 'end_stone_bricks');
    for (let x=-11;x<=11;x++) for (let z=-8;z<=9;z++) if (Math.hypot(x-1.6, z-1.6) > 3.2) X.put(x, 10, z, Math.abs(x) % 4 === 0 ? 'void_slate_bricks' : 'end_stone_bricks'); for (const [x,z] of [[-7,7],[7,7]]) for (let y=1;y<=9;y++) X.put(x, y, z, y === 1 || y === 9 ? 'chiseled_end_stone_bricks' : 'void_slate_bricks');
    X.C = X.mob('chainbound-crawler', {s:1.12}); X.P = X.player(); for (let k=0;k<5;k++) X.put(-2, 9-k, -3, 'chain'); X.co = new TH.Group(); X.co.position.set(-2,4.6,-3); X.blk('bound_cocoon', 0, -.62, 0, {g:X.co, s:1.5}); X.s.add(X.co);
    const bx = window.WK.bx; X.ar = new TH.Group(); bx(X.ar,0,0,0,.05,.05,.8,'#8a6a42'); bx(X.ar,0,0,.42,.1,.1,.1,'#d8d8d8'); bx(X.ar,0,0,-.36,.16,.02,.16,'#f2f2f2'); bx(X.ar,0,0,-.36,.02,.16,.16,'#f2f2f2'); X.s.add(X.ar);
    X.bow = X.P.archer(true);
    X.links = Array.from({length:26}, () => { const m = blk(X.s,'chain',0,0,0,{s:.5}); m.visible = false; return m; }); X.lg = X.blk('lantern', 2.3, .5, 2.7); X.lan = X.lamp(V3(2.3,.75,2.7), '#ffb25e', 0, 12); X.glow = X.lamp(V3(), '#8ff0d8', .3, 5); X.shaft(V3(2.6,11,2.9), V3(.9,-.4,.7), 3, '#e4d6ff', .09);
    X.trn = (o, want, rate) => o.hd = o.hd === undefined || !X.dt ? want : o.hd + Math.atan2(Math.sin(want-o.hd), Math.cos(want-o.hd))*(1 - Math.exp(-X.dt*rate)); X.gz = (P, to, r=9) => { P.lk = !P.lk || !X.dt ? to.clone() : P.lk.lerp(to, 1 - Math.exp(-X.dt*r)); P.look(P.lk); }; },
  upd(t, X){
    const C = X.C, P = X.P, hp = V3(-2,3.7,-3), g0 = V3(-2,0,-2.6);
    // ---- it: drops, gathers itself, walks steadily, turns an arrow, rears twice, bites, and walks into the light
    const K = [[3.32,-2,0,-2.6],[6.3,-2,0,-2.6],[8.3,-1,0,-1],[11.5,-1,0,-1],[11.7,-1.35,0,-1.35],[12.6,-1.35,0,-1.35],[14.85,-1.35,0,-1.35],[15.2,.25,0,.3],[15.95,.25,0,.3],[16.2,-.7,0,-.7],[18.5,-.7,0,-.7],[20.4,1.0,0,1.15],[20.9,1.0,0,1.15],[22.0,2.1,0,1.55],[23.4,3.55,0,2.75],[26,4.0,0,3.35]], cp = kf(K, t), cv = kf(K,t+.05).sub(kf(K,t-.05)), cs = Math.hypot(cv.x,cv.z)/.1;
    const PK = [[0,6.4,0,5.6],[2.5,1.5,0,2.5],[3.3,1.5,0,2.5],[3.75,2.7,0,3.3],[6.6,2.7,0,3.3],[7.8,3.8,0,4.2],[14.24,3.8,0,4.2],[14.8,1.35,0,1.5],[15.98,1.35,0,1.5],[16.75,3.7,0,4.1],[19.3,3.7,0,4.1],[20.6,5.2,0,5.5],[21.6,5.2,0,5.5],[22.6,7.8,0,6.2]], pv = kf(PK,t+.05).sub(kf(PK,t-.05)), ps = Math.hypot(pv.x,pv.z)/.1;
    const face = C.g.position.clone().add(V3(0,.5,0)); P.path(PK, t); P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0;
    P.g.rotation.y = X.trn(P, t < 2.5 ? Math.atan2(pv.x, pv.z) : t > 16 && t < 16.6 || t > 21.6 ? Math.atan2(pv.x+.001, pv.z) : yaw(P.g.position, t < 3.2 ? V3(-2,0,-3) : cp), 11);
    C.g.visible = t > 2.82; C.g.rotation.order = 'YXZ'; C.g.rotation.x = 0; const u = cl((t-2.84)/.46);
    if (t < 3.3){ C.g.position.copy(hp).lerp(g0, u*u); C.g.rotation.y = C.hd = .75; C.g.rotation.x = .5*(1-u); } else { C.g.position.copy(cp); C.g.rotation.y = X.trn(C, t > 20.9 && t < 23 ? Math.atan2(cv.x,cv.z) : yaw(cp, t > 18.5 ? V3(5,0,4.6) : P.g.position), t > 20 ? 4 : 7); const up = seg(t,10.4,10.75)*(1-seg(t,11.5,11.7)) + seg(t,12.75,13.1)*(1-seg(t,13.86,13.98)); C.g.rotation.x = -.24*up; C.g.position.y += .2*up; }
    C.seq2([[0,'leap'],[3.3,'freeze'],[4.2,'idle_twitch',1.2],[6.25,'walk',.55],[8.35,'idle'],[9.2,'deflect'],[9.55,'idle_taste',1.5],[10.4,'lash_windup'],[11.5,'hurt'],[11.95,'idle_twitch'],[12.75,'lash_windup'],[13.85,'lash'],[14.2,'yank'],[14.82,'walk',1.1],[14.98,'bite_windup'],[15.25,'bite'],[15.95,'hurt'],[16.4,'idle_taste'],[18.45,'walk',.5],[20.45,'freeze'],[20.9,'walk',.45],[23.45,'stalk',.8]], t, .14); C.hurt(t > 11.5 && t < 11.9 || t > 15.97 && t < 16.3 ? 1 : 0); C.still = t > 20.4 && t < 20.9;
    // ---- the player: bow, haul, bite, and a lantern set between them
    X.gz(P, t < 3.2 ? V3(-2,4.4,-3) : t > 17 && t < 17.7 ? V3(2.3,.2,2.7) : face); const aimed = (seg(t,8.0,8.4)*(1-seg(t,9.5,9.8)) + seg(t,10.5,10.8)*(1-seg(t,12.4,12.8))), dr = t < 9.6 ? seg(t,8.3,8.85)*(t < 8.96 ? 1 : 0) : seg(t,10.7,11.15)*(t < 11.24 ? 1 : 0), R = P.parts.right_arm, L = P.parts.left_arm;
    if (aimed > 0){ R.rotation.x = lerp(R.rotation.x, -1.5, aimed); R.rotation.y = -.35*aimed - dr*.35; R.rotation.z = 0; L.rotation.x = lerp(L.rotation.x, -1.5, aimed); L.rotation.y = .35*aimed; L.rotation.z = 0; } else { R.rotation.y = L.rotation.y = 0; L.rotation.x -= .25; }
    X.bow.pull(dr); X.sword.visible = t > 12.9; X.bow.visible = !X.sword.visible;
    const hop = seg(t,3.34,3.75); if (hop > 0 && hop < 1) P.g.position.y = Math.sin(hop*Math.PI)*.3; const hl = seg(t,14.22,14.36)*(1-seg(t,14.86,15.12)); if (hl > 0){ P.g.rotation.x = -.42*hl*(1-seg(t,14.8,15)*.6) ; P.parts.right_leg.rotation.x = -.7*hl; P.parts.left_leg.rotation.x = -.45*hl; R.rotation.x = -1.3*hl; L.rotation.x = -1.2*hl; if (t < 14.8) P.g.position.y = .12*Math.abs(Math.sin((t-14.2)*16)); }
    P.swing(t, 15.84, 1.3); P.hurt(t > 14.2 && t < 14.5 || t > 15.4 && t < 15.75 ? 1 : 0); const put = seg(t,17.0,17.25)*(1-seg(t,17.5,17.9)); if (put > 0){ P.g.position.y -= .3*put; P.g.rotation.x = .35*put; P.parts.right_leg.rotation.x = .75*put; P.parts.left_leg.rotation.x = -.85*put; R.rotation.x = -1.0*put; }
    X.lg.visible = t > 17.25; X.lan.intensity = t > 17.25 ? 1.3*(1 + Math.sin(t*13)*.05 + Math.sin(t*7.7)*.05) : 0;
    // ---- the cocoon: shakes in fits, and its seams burn before it goes
    const fit = Math.max(0, Math.sin(t*4.4))*seg(t,.2,.5)*.6 + seg(t,1.9,2.8)*1.2; X.co.visible = t < 2.84; X.co.rotation.z = Math.sin(t*31)*.055*fit; X.co.rotation.x = Math.sin(t*23)*.045*fit; X.co.scale.setScalar(1 + seg(t,2.3,2.84)*.12 + Math.sin(t*36)*.02*fit);
    // ---- the arrows: one glances off its plates, one goes in while it rears
    C.g.updateMatrixWorld(true); const hd = C.g.localToWorld(V3(0,.42,.6)), sh = v => { P.g.updateMatrixWorld(true); return P.g.localToWorld(V3(0,1.42,.75)); }; if (t < 8.96) X.a0 = sh(); if (t > 9.6 && t < 11.24) X.a0 = sh(); if (t > 9 && t < 9.2 || t < 9.2) X.pl = C.g.localToWorld(V3(0,.52,.5)); const v1 = (t-8.96)/.24, v2 = (t-11.24)/.26, bl = C.ready ? C.wpos('abdomen') : hd;
    X.ar.visible = v1 > 0 && t < 10.2 || v2 > 0 && v2 < 1; if (v1 > 0 && v1 < 1){ X.ar.position.copy(X.a0).lerp(X.pl, v1); X.ar.lookAt(X.pl); } else if (v1 >= 1 && t < 10.2){ const w = t-9.2; X.ar.position.copy(X.pl).add(V3(w*2.6, 3.4*w-5*w*w, w*.6)); X.ar.rotation.set(w*16, w*9, 0); if (X.ar.position.y < .06){ X.ar.position.y = .06; X.ar.rotation.set(0, 2, 0); } } else if (v2 > 0 && v2 < 1){ X.ar.position.copy(X.a0).lerp(bl, v2); X.ar.lookAt(bl); }
    // ---- the chain: whips out, bites, goes taut, hauls
    const ck = seg(t,13.92,14.2)*(1-seg(t,15.0,15.3)), tl = C.ready ? C.wpos('chain_2') : hd, en = tl.clone().lerp(P.g.position.clone().add(V3(0,1.0,0)), ck), n1 = X.links.length-1, sag = t < 14.2 ? 1.3*Math.sin((t-13.92)/.28*Math.PI) : t < 14.8 ? .06*Math.sin(t*60) : .5*seg(t,14.8,15.1);
    X.links.forEach((m, i) => { m.visible = ck > .02; if (!m.visible) return; const at = q => { const p = tl.clone().lerp(en, q); p.y += Math.sin(q*Math.PI)*sag*(t < 14.8 ? 1 : -1)*(t < 14.2 ? Math.sin(q*Math.PI*2)*.5+.8 : 1); if (p.y < .08) p.y = .08; return p; }, q = i/n1; m.position.copy(at(q)); m.scale.set(.5, Math.max(.3, tl.distanceTo(en)/n1*1.06), .5); m.quaternion.setFromUnitVectors(V3(0,1,0), at(Math.min(1,q+.03)).sub(at(Math.max(0,q-.03))).normalize()); m.rotateY(i%2 ? 1.57 : 0); });
    const rear = t > 10.4 && t < 11.5 || t > 12.75 && t < 13.9; X.glow.position.copy(hd).add(V3(0,.35,0)); X.glow.intensity = t < 2.84 ? .5 + fit*.9 : rear ? .55 : .16; if (t < 2.84) X.glow.position.set(-1.5,3.4,-1.9);
    if (cs > .3 && t > 3.4 && t < 23){ const d = C.ready ? C.wpos('chain_5') : cp; X.pour('sp', 9, n => X.emit('crit', d.clone().setY(.08), {n, r:.05, sp:.8, v:[0,.7,0], size:.07, life:.3, g:4, col:'#ffd9a0'})); }
    X.c = low(C,.4); X.hd = hd; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.mid = X.c.clone().lerp(X.pc,.5);
  },
  shots:[[0, {on:X => X.pc.clone().lerp(V3(-2,3.9,-3), .62), at:(X,t,u) => V3(-5.0+u*.3,5.5-u*.3,-3.4+u*.2), fov:54, focus:(X,t) => V3(-2,4,-3).lerp(X.pc, seg(t,.5,1)), dof:.9}],
    [1.55, {on:X => V3(-2,3.7,-3), at:(X,t,u) => V3(-1.0,1.3+u*.5,-.9-u*.3), fov:46, fov2:40, roll:-5, roll2:3, dof:.7}],
    [2.8, {on:X => V3(-.5,.95,-.4), at:() => V3(-4.4,.5,-3.7), fov:56, dof:.6}],
    [4.2, {on:(X,t) => X.C.g.position.clone().add(V3(0,.45,0)).lerp(X.hd, seg(t,4.6,5.8)), at:(X,t,u) => { const a = X.C.g.rotation.y + 2.6 - ss(u)*2.75, r = 2.5 - u*.55; return X.C.g.position.clone().add(V3(Math.sin(a)*r, .95-u*.45, Math.cos(a)*r)); }, fov:46, focus:(X,t) => X.C.wpos('chain_3').lerp(X.hd, seg(t,4.7,5.6)), dof:.8}],
    [6.3, {on:X => X.c.clone().add(V3(0,-.05,0)), at:X => X.C.g.position.clone().add(V3(2.6,.4,-.35)), fov:48, follow:12, dof:.8}],
    [7.7, {on:X => X.hd.clone().lerp(X.pc,.22), at:(X,t,u) => X.P.g.position.clone().add(V3(1.35-u*.1,1.6,.05)), fov:40, fov2:34, focus:(X,t) => X.pc.clone().lerp(X.hd, seg(t,7.9,8.3)), dof:.8}],
    [8.93, {on:(X,t) => X.pl || X.hd, at:(X,t) => { const v = cl((t-8.96)/.24); return X.a0.clone().lerp(X.pl, Math.min(v*.8, .74)).add(V3(.3,.22,.45)); }, fov:50, dof:.6}],
    [9.65, {on:X => X.c, a:[70,10,4.4], b:[58,8,4], fov:44, dof:.7}],
    [10.35, {on:X => X.hd.clone().add(V3(0,.35,0)), at:X => X.C.g.position.clone().add(V3(1.35,.32,2.1)), fov:54, fov2:48, dof:.8}],
    [11.18, {on:X => X.c.clone().add(V3(.35,.15,.25)), at:() => V3(1.25,.85,-2.7), fov:50, dof:.7}],
    [12.7, {on:X => X.c.clone().add(V3(0,.45,0)), at:X => X.C.g.position.clone().add(V3(-1.9,.4,1.9)), fov:52, dof:.7}],
    [13.8, {on:X => X.c.clone().add(V3(.5,.35,.6)), at:() => V3(3.3,1.0,2.5), fov:46, dof:.5}],
    [14.2, {on:X => X.pc.clone().add(V3(-.3,-.3,-.2)), at:(X,t,u) => V3(-.55,.5,1.15), fov:58, dof:.5, follow:10}],
    [15.1, {on:X => X.hd.clone().lerp(X.pc,.45), at:() => V3(2.9,.7,-.7), fov:52, dof:.6}],
    [16.15, {on:X => X.pc.clone().add(V3(-.3,-.35,-.2)), at:(X,t,u) => V3(.4,.55+u*.1,4.9-u*.7), fov:52, dof:.6, follow:7}],
    [18.35, {on:X => V3(1.3,.6,1.4), at:(X,t,u) => V3(6.0-u*.4,1.35-u*.35,3.5), fov:46, fov2:42, focus:X => X.hd, dof:.6}],
    [20.85, {on:X => X.hd.clone().add(V3(0,.12,0)), at:(X,t,u) => V3(5.4,.42,4.15+u*.35), fov:48, focus:X => X.hd, dof:.9, follow:9}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.6,'Something stirs in the Bound Cocoon.'],[3.2,''],[4.4,'A Seam Crawler, yoked and plated.'],[8.0,'From the front, arrows glance off.'],[10.45,'It rears to lash. Now they don’t.'],[12.8,''],[14.0,'The chain hauls you in.'],[16.2,''],[17.4,'A Seam Crawler would fear the light.'],[20.9,'This one is past that.'],[25.4,'']],
  cues:[[.35,X => X.snd('chainbound_crawler/stir')],[1.6,X => { X.snd('chainbound_crawler/stir',1,1.1); }],...[.5,1.8,2.1,2.4,2.6].map(a => [a, X => X.bits('bound_cocoon', V3(-2,3.9,-3), a > 2 ? 4 : 2, {sp:1, up:.3})]),[2.84,X => { X.snd('chainbound_crawler/hatch'); X.bits('bound_cocoon', V3(-2,4.2,-3), 26, {sp:5, up:1}); X.shake(.6); X.flash(V3(-1.6,3.6,-2),'#9ff5dc',1.2,.35); }],[3.32,X => { X.snd('chainbound_crawler/clank'); X.C.jolt(1.6); X.shake(1.2); X.emit('poof', V3(-2,.1,-2.6), {n:20, flat:true, v:[0,.3,0], sp:2.6, r:.3, size:.45, life:.7, col:'#d9d6ae', add:false, op:.6}); X.bits('end_stone_bricks', V3(-2,.1,-2.6), 7, {sp:3}); }],[4.5,X => X.snd('chainbound_crawler/ambient',.8)],[6.3,X => X.snd('chainbound_crawler/step')],[7.1,X => X.snd('chainbound_crawler/step')],[7.8,X => X.snd('chainbound_crawler/clank',.35)],
    [9.2,X => { X.snd('chainbound_crawler/clank'); X.C.jolt(.7); X.shake(.5); X.emit('crit', X.pl, {n:9, sp:3.4, v:[.8,1.4,.4], size:.13, life:.45, g:5, col:'#fff0c8'}); X.flash(X.pl.clone().add(V3(.2,.4,.3)),'#fff2c8',1,.2); }],[10.4,X => X.snd('chainbound_crawler/windup')],[11.5,X => { X.shake(.5); X.snd('chainbound_crawler/ambient',.9,1.25); X.emit('crit', X.c.clone().add(V3(0,.3,0)), {n:9, sp:3.2, v:[-.4,1.4,0], size:.2, life:.5, g:5}); }],
    [12.75,X => X.snd('chainbound_crawler/windup')],[13.88,X => X.snd('chainbound_crawler/lash')],[14.2,X => { X.shake(1.3); X.snd('chainbound_crawler/clank'); X.emit('crit', X.pc, {n:8, sp:2.8, v:[0,1,0], size:.18, life:.45, g:5}); }],...[14.35,14.5,14.65,14.8].map(a => [a, X => X.emit('poof', X.P.g.position.clone().setY(.12), {n:6, flat:true, v:[.4,.3,.4], sp:1, r:.2, size:.35, life:.6, col:'#d9d6ae', add:false, op:.6})]),
    [15.0,X => X.snd('chainbound_crawler/rear')],[15.42,X => { X.snd('chainbound_crawler/bite'); X.shake(.8); X.emit('crit', X.pc.clone().add(V3(-.2,-.4,-.2)), {n:4, sp:2.6, v:[0,1,0], size:.18, life:.45, g:5}); }],[15.98,X => { X.snd('chainbound_crawler/clank',.9,1.1); X.shake(.6); X.emit('crit', X.hd, {n:9, sp:3.2, v:[0,1.4,0], size:.18, life:.45, g:5}); }],...[14.9,15.5,16.4,16.9].map(a => [a, X => X.emit('effect', X.pc.clone().add(V3(0,-.4,0)), {n:4, r:.4, v:[0,.8,0], sp:.3, life:1, size:.2, col:'#8fb0d8'})]),
    [17.25,X => { X.flash(V3(2.3,1.2,2.7),'#ffc27a',.9,.4); X.emit('poof', V3(2.3,.1,2.7), {n:7, flat:true, v:[0,.25,0], sp:.9, r:.2, size:.28, life:.6, col:'#d9d6ae', add:false, op:.6}); }],[18.5,X => X.snd('chainbound_crawler/step')],[19.4,X => X.snd('chainbound_crawler/step')],[20.4,X => X.snd('chainbound_crawler/ambient',.8)],[20.95,X => X.snd('chainbound_crawler/step')],[21.8,X => X.snd('chainbound_crawler/step')],[22.6,X => X.snd('chainbound_crawler/clank',.6)],[23.6,X => X.snd('chainbound_crawler/ambient')]], more:[{
  // ---- the second part: at ease, on the wall, up close, and an end to the cocoon
  dur:24, uses:X => [X.C, X.P],
  set(X){ X.dl = X.lamp(V3(0,4,2), '#c8c4ff', 0, 12); X.ch = new TH.Group(); X.blk('chain', 0, 0, 0, {g:X.ch, s:.55}); X.s.add(X.ch); X.ch.visible = false; X.St = window.TR.dropped(X, 'string'); X.sword = X.P.hold('sword', .05); },
  upd(t, X){
    const C = X.C, P = X.P; X.links.forEach(m => m.visible = false); X.ar.visible = false; X.lg.position.y = .5; X.lan.position.set(2.3,.75,2.7); X.lan.intensity = 1.1+Math.sin(t*12)*.05; X.dl.intensity = .9; X.sword.visible = true; X.bow.scale.setScalar(1e-4);
    // ---- it: grooms, climbs the wall and works its silk, comes down for him
    const K = [[0,-1.2,0,-2.6],[3.6,-1.2,0,-2.6],[4.9,-3.4,0,-7.1],[9.4,-3.4,0,-7.1],[9.41,-3.0,0,-3.4],[11.2,-.2,0,-.3],[12.3,-.2,0,-.3],[12.5,.35,0,.25],[24,.35,0,.25]], cp = kf(K, t), cv = kf(K,t+.05).sub(kf(K,t-.05)); C.g.rotation.order = 'YXZ'; C.g.rotation.x = C.g.rotation.z = 0; const wall = t > 4.9 && t < 9.4; C.onWall = wall;
    if (wall){ C.g.position.set(-3.4, lerp(.4,3.4,seg(t,4.9,6.4)), -7.46); C.orient(V3(0,0,1), V3(Math.sin(t*1.1)*.1,1,0)); C.hd = undefined; } else { C.g.position.copy(cp); C.g.rotation.y = X.trn(C, Math.hypot(cv.x,cv.z) > .03 ? Math.atan2(cv.x,cv.z) : t < 5 ? .7 : yaw(cp, P.g.position), 8); }
    C.seq2([[0,'idle_groom'],[3.55,'walk'],[4.9,'climb',1.2],[6.45,'spin'],[9.4,'walk',1.2],[11.2,'freeze'],[11.4,'bite_windup',2],[12.25,'bite_miss'],[13.3,'hurt'],[13.75,'freeze'],[14.3,'hurt'],[14.6,'death']], t, .12); C.hurt(t > 13.28 && t < 13.6 || t > 14.28 && t < 14.7 ? 1 : 0); C.g.visible = t < 16.1;
    X.St(t, 16.1, V3(.75,0,.0)); X.ch.visible = t > 16.1; const q = t-16.1; X.ch.position.set(.05, .3 + Math.max(0,Math.sin(Math.min(q/.45,1)*Math.PI))*.4 + Math.sin(q*2.4)*.05, .5); X.ch.rotation.y = q*1.6;
    // ---- the cocoon: it stirs again, and he puts an end to it
    const br = t > 21.0; X.co.visible = !br; const w = seg(t,17.6,19)*(br ? 0 : 1), hitk = [19.8,20.4].reduce((a,h) => a + (t > h ? Math.exp(-(t-h)*8) : 0), 0); X.co.rotation.set(Math.sin(t*17)*.05*w+hitk*.2, 0, Math.sin(t*13)*.07*w); X.co.scale.setScalar(1+Math.sin(t*15)*.03*w-hitk*.06);
    // ---- the player
    const PK = [[9,5.4,0,5.2],[10.4,1.5,0,1.6],[11.95,1.5,0,1.6],[12.25,2.3,0,2.3],[12.95,2.3,0,2.3],[13.2,1.55,0,1.25],[14.9,1.55,0,1.25],[15.7,3.2,0,.4],[16.9,3.2,0,.4],[18.9,-1.2,0,-1.75],[22.2,-1.2,0,-1.75],[24,-1.2,0,-1.75]], pv = kf(PK,t+.05).sub(kf(PK,t-.05)), up = V3(-2,3.9,-3); P.g.visible = t > 8.9; P.path(PK, t); P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0; P.g.rotation.y = X.trn(P, Math.hypot(pv.x,pv.z) > .1 && (t < 10.6 || t > 16.9) ? Math.atan2(pv.x,pv.z) : yaw(P.g.position, t > 18.6 ? up : cp), 10); X.gz(P, t > 17.2 ? up : low(C,.4)); P.parts.right_arm.rotation.x = -.35; P.swing(t, 13.16, 1.15); P.swing(t, 14.16, 1.1); [19.68,20.28,20.88].forEach(h => { P.swing(t, h, 1.2); }); if (t > 19.5 && t < 21.1) P.parts.right_arm.rotation.x -= 1.3; P.parts.left_arm.rotation.x = -.15;
    X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.c = low(C,.45); C.g.updateMatrixWorld(true); X.hd = C.ready ? C.wpos('head') : X.c; X.glow.position.copy(X.hd).add(V3(0,.3,.3)); X.glow.intensity = t < 16 ? .25 : 0; X.up = up;
  },
  shots:[
    [0, {on:X => X.c.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(1.0-u*.4,.55,-.3-u*.2), fov:46, fov2:40, focus:X => X.hd, dof:.8}],
    [4.4, {on:X => X.c, at:(X,t,u) => V3(-1.4-u*.4,1.7+u*.8,-3.6), fov:50, follow:5, dof:.6}],
    [9.35, {on:X => X.c.clone().lerp(X.pc,.45), at:(X,t,u) => V3(-2.7+u*.3,.9,3.0), fov:60, follow:6, dof:.4}],
    [12.75, {on:X => X.c.clone().lerp(X.pc,.35), at:(X,t,u) => V3(3.6-u*.2,.9,-1.6), fov:50, follow:6, dof:.5}],
    [16.0, {on:X => V3(.45,.35,.2), at:(X,t,u) => V3(-.7+u*.2,.75,2.6-u*.3), fov:42, dof:.9}],
    [17.7, {on:X => X.up.clone().lerp(X.pc,.42), at:(X,t,u) => V3(1.3-u*.2,1.5,.3), fov:58, dof:.3}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.6,'Between fights it grooms round its plates,'],[4.8,'climbs, and works its silk.'],[9.2,''],[10.6,'Up close it rears, and bites where you stood.'],[12.7,'Then it is your turn.'],[14.8,''],[16.3,'String, and one time in five a Chain.'],[18.2,'But the cocoon only rests, and hangs another.'],[20.9,'So break it.'],[23.4,'']],
  cues:[[.8,X => X.snd('chainbound_crawler/ambient',.7)],[3.7,X => X.snd('chainbound_crawler/step',.8)],[5.1,X => X.snd('chainbound_crawler/step',.7)],[5.8,X => X.snd('chainbound_crawler/clank',.35)],[7.4,X => X.snd('chainbound_crawler/ambient',.5)],[9.6,X => X.snd('chainbound_crawler/step')],[10.4,X => X.snd('chainbound_crawler/step')],[11.42,X => X.snd('chainbound_crawler/rear')],[12.4,X => { X.snd('chainbound_crawler/bite',.8); X.shake(.4); dust(X, V3(.9,.1,.8), 9, 1.8, .3); }],
    ...[13.28,14.28].map((a,i) => [a, X => { X.snd(i ? 'chainbound_crawler/death' : 'chainbound_crawler/hurt'); X.shake(.6); X.emit('crit', X.c, {n:10, sp:3.4, v:[-.6,1.6,-.5], size:.2, life:.5, g:5}); }]),[16.05,X => { X.snd('chainbound_crawler/clank',.7); X.emit('poof', V3(.35,.3,.25), {n:14, r:.4, v:[0,.5,0], sp:.8, size:.4, life:.8, col:'#e6e2f0', add:false, op:.7}); }],[18.0,X => X.snd('chainbound_crawler/stir')],
    ...[19.8,20.4].map(a => [a, X => { X.shake(.4); X.bits('bound_cocoon', V3(-2,3.6,-2.5), 7, {sp:2.4}); X.snd('chainbound_crawler/clank',.6); }]),[21.0,X => { X.snd('chainbound_crawler/hatch'); X.shake(.8); X.bits('bound_cocoon', V3(-2,3.8,-3), 28, {sp:4.6, up:1}); X.bits('chain', V3(-2,4.4,-3), 5, {sp:2}); }]]
  }]});

// ---------- Chorus Crawler: works the grove, and moves whoever hurts one ----------
trailer('chorus-crawler', {...window.TRSETS.GROVE, title:'Chorus Crawler', dur:28, still:4.9, shadow:14, amb:.46, ambCol:'#d8c4f4', skyCol:'#9ab8d8', bounce:'#7a5a52', key:.44, keyCol:'#ffdcc4', keyAt:[9,9,10], rim:.62, rimCol:'#e09cff', fill:.26, fillCol:'#ffdcc4', tint:'#fff0ee', lift:'#140a1c', bloom:1.05, slow:[[15.3,15.46,.35]],
  set(X){ window.TRSETS.grove(X, 14); X.put(2,1,-2,'chorus_hive'); X.put(2,2,-2,'chorus_hive'); X.put(3,1,-3,'chorus_litter_block'); X.pl = SET.chorus(X, 0, 0, 1);
    [[3,-1,'chorus_litter'],[1,-3,'breathbloom'],[4,-2,'grove_sprout'],[4,-1,'grove_sprout'],[-1,-2,'chorus_litter'],[-2,-1,'grove_sprout'],[-2,-2,'grove_sprout'],[-1,-3,'domain_coral'],[2,3,'chorus_litter'],[4,4,'grove_sprout'],[-3,1,'breathbloom'],[0,5,'grove_sprout'],[-4,2,'grove_sprout'],[5,1,'domain_coral'],[5,2,'grove_sprout']].forEach(([x,z,b]) => { if (!X.has(x,1,z) && X.has(x,0,z)) X.put(x,1,z,b); });
    X.C = [0,1,2,3].map(i => X.mob(i === 3 ? 'chorus-crawler@nymph' : 'chorus-crawler', {s:[1.25,1.2,1.15,.66][i]})); X.P = X.player('#4a8f4a');
    X.stab = new TH.Group(); X.stab.position.y = .5; window.WK.bx(X.stab, 0, 0, 0, .6, .98, .6, 'stabilised_chorus_plant'); X.s.add(X.stab); X.stab.visible = false; X.th = [0,1,2,3].map(i => X.beam(i%2 ? '#bfe6ff' : '#f0c8ff', .012)); X.puffl = X.lamp(V3(0,1,1), '#c58cff', 0, 8); X.hv = X.lamp(V3(2,1.2,-1), '#ffb46a', .5, 5);
    X.py = Math.max(0, X.floor(-5, 5)); X.trn = (o, want, rate) => o.hd = o.hd === undefined || !X.dt ? want : o.hd + Math.atan2(Math.sin(want-o.hd), Math.cos(want-o.hd))*(1 - Math.exp(-X.dt*rate)); X.gz = (P, to, r=8) => { P.lk = !P.lk || !X.dt ? to.clone() : P.lk.lerp(to, 1 - Math.exp(-X.dt*r)); P.look(P.lk); };
    X.go = (A, K, t, look, rate=8) => { const p = kf(K, t), v = kf(K,t+.06).sub(kf(K,t-.06)); A.onWall = false; A.at(p, X.trn(A, Math.hypot(v.x,v.z) > .03 ? Math.atan2(v.x,v.z) : look ? yaw(p, look) : A.hd || 0, rate)); };
    X.stem = (A, y, a, dir=1, tilt=0) => { const s = Math.sin(a), k = Math.cos(a), R = .3; A.onWall = true; A.g.position.set(s*R, y, k*R); A.orient(V3(s,0,k), V3(k*tilt,dir,-s*tilt)); A.hd = a; };
    // its climbing clips tip it up a wall themselves; on a stem it is laid against the bark already
    X.lay = A => { if (!A.ready) return; const b = A.bone('root'), q = A.M.rest.root; b.position.copy(q.p); b.rotation.copy(q.r); }; },
  upd(t, X){
    const P = X.P, [a,b,c,n] = X.C, O = V3(), eye = V3(P.g.position.x, 1.2, P.g.position.z), calm = t < 13.15 || t > 18, scare = t > 13.35 && t < 15.7;
    // ---- a: leads the file, climbs and chews, is struck off the stem, puffs, carries its load home
    if (t < 3.6){ X.go(a, [[0,3.0,0,3.0],[3.6,.4,0,1.05]].map(k => k), t*.86+.5); a.seq2([[0,'walk',1.1]], t); }
    else if (t < 13.15){ X.stem(a, lerp(.55, 1.55, seg(t,3.6,5.0)) + seg(t,7.2,8.2)*.35, .55 + seg(t,7.2,8.2)*.25, 1, Math.sin(t*.9)*.12); a.seq2([[3.6,'walk'],[4.95,'chew'],[7.2,'walk'],[8.2,'groom'],[10.2,'chew'],[12.2,'groom']], t); }
    else if (t < 13.6){ const u = cl((t-13.15)/.4); a.onWall = true; a.g.position.copy(arc(V3(.22,1.8,.2), V3(.95,0,.55), u, .35)); a.g.rotation.set(-u*6.28 + (u < 1 ? 1.57*(1-u) : 0), 2.4, 0); a.hd = 2.4; a.seq2([[13.15,'hurt']], t); }
    else { X.go(a, [[18.7,.95,0,.55],[20.6,2,0,-.95],[28,2,0,-.95]], t, t < 18.7 ? eye : V3(2,0,-3), 7); a.g.rotation.x = a.g.rotation.z = 0; a.seq2([[13.15,'hurt'],[13.62,'idle_scan',2],[14.05,'swell'],[15.22,'puff'],[15.95,'idle_settle'],[18.7,'walk',1.1],[20.6,'idle_tap',1.4],[21.3,'enter_hive']], t); a.g.visible = t < 22.05; } if (t < 13.6) a.g.visible = true;
    a.hurt(t > 13.15 && t < 13.55 ? 1 : 0); a.still = scare;
    // ---- b: weaves the lowest block stable, and goes back to it afterwards
    X.go(b, [[0,4.1,0,3.5],[4.6,-.2,0,1.5],[5.6,-.75,0,.62],[28,-.75,0,.62]], t, t > 13.3 && t < 18.2 ? eye : O, 9); b.seq2([[0,'walk',1.1],[5.6,'idle_tap'],[6.5,'weave'],[9.3,'idle_settle'],[10.9,'groom'],[13.35,'idle_scan',2],[14.25,'swell'],[15.38,'puff'],[16.1,'idle_settle'],[18.4,'weave']], t); b.still = scare;
    // ---- c: third in the file, forages, and takes the stem over at the end
    if (t < 20.8){ X.go(c, [[0,5.2,0,3.9],[4.8,1.6,0,2.0],[7.4,1.6,0,2.0],[8.6,1.75,0,1.4],[18.6,1.75,0,1.4],[20.8,.28,0,.42]], t, t > 13.3 && t < 18.2 ? eye : t > 10 ? eye : V3(3,0,0), 7); c.seq2([[0,'walk',1.1],[4.8,'idle_scan'],[7.4,'walk'],[8.6,'idle_tap'],[11.4,'groom'],[13.35,'idle_scan',2],[14.45,'swell'],[15.54,'puff'],[16.2,'idle_settle'],[18.6,'walk']], t); }
    else { X.stem(c, lerp(.45,1.7,seg(t,20.8,23)), t < 25.2 ? .55 : -.75, 1, Math.sin(t*.9)*.12); c.seq2([[18.6,'walk'],[23,'chew']], t); } c.still = scare;
    // ---- the nymph: late for everything
    const nh = seg(t,13.3,13.6); X.go(n, [[0,7.4,0,4.9],[1.0,6.6,0,4.6],[2.7,4.15,0,3.6],[3.6,3.0,0,3.1],[6.2,2.1,0,2.7],[10.4,2.1,0,2.7],[11.0,1.1,0,2.5],[11.3,1.1,0,2.5],[11.7,.36,0,2.36],[12.35,.36,0,2.36],[12.8,1.3,0,2.2],[13.25,1.3,0,2.2],[13.7,2.35,0,1.1],[19.8,2.35,0,1.1],[20.4,2.6,0,.5],[21.6,2.1,0,-.35],[23.9,2.1,0,-.35],[24.5,2,0,-1.0],[28,2,0,-1.0]], t, t < 6.4 ? V3(.5,0,2) : t < 13.3 ? eye : t < 18.4 ? eye : t < 22.1 ? V3(2,0,-3) : t < 23.8 ? V3(.6,0,2.4) : V3(2,0,-3), 9);
    n.seq2([[0,'scurry',1.2],[3.4,'walk'],[6.2,'idle_scan'],[10.4,'scurry'],[11,'idle_scan',1.6],[11.3,'walk'],[11.7,'idle_tap',1.5],[12.35,'scurry'],[13.05,'hop'],[13.3,'scurry'],[13.75,'idle_scan',2],[19.8,'scurry'],[21.6,'idle_tap'],[22.2,'idle_scan',1.5],[23.4,'hop'],[23.9,'scurry'],[24.6,'enter_hive']], t); if (t > 3.0 && t < 3.4) n.g.position.y = Math.sin((t-3.0)/.4*Math.PI)*.18; n.g.visible = t < 25.35;
    // ---- the player: kneels to look, strikes one, is somewhere else, comes back to watch
    const gone = t > 15.36, Y = X.py, K1 = [[0,-5.4,0,6.6],[8.6,-4.2,0,6.0],[10.5,-.35,0,2.95],[12.45,-.35,0,2.95],[12.95,.1,0,1.75],[13.7,.1,0,1.75],[14.3,.0,0,2.6],[15.36,.0,0,2.6]], K2 = [[15.36,-5,Y+1.1,5],[15.9,-5,Y+1.1,5],[16.2,-5,Y,5],[28,-5,Y,5]];
    if (t < 20) P.path(gone ? K2 : K1, t); else { P.g.position.set(-2.1, X.fy = 0, 3.4); P.walk(0, 0); }
    P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0; const pv = kf(K1,t+.05).sub(kf(K1,t-.05)); P.g.rotation.y = X.trn(P, !gone && t < 14 && Math.hypot(pv.x,pv.z) > .05 ? Math.atan2(pv.x,pv.z) : gone && t < 20 ? (t < 17.2 ? 2.4 + Math.sin((t-15.9)*3.2)*1.1 : yaw(P.g.position, V3(.5,0,1))) : yaw(P.g.position, V3(.7,0,.4)), 8);
    X.gz(P, t < 10.3 ? V3(.3,.8,.6) : t < 12.4 ? low(n,.1) : t < 13.7 ? low(a,.2) : t < 14.4 ? low(b,.1) : t < 14.9 ? low(c,.1) : t < 15.36 ? low(a,.2) : t < 16.6 ? V3(-5+Math.sin(t*4)*3,Y+.4,2) : t < 17.3 ? V3(-5,Y+.2,5.6) : t < 20 ? V3(.5,1,.5) : t < 22 ? low(a,.3) : V3(.6,1.2,-.3), gone && t < 17 ? 12 : 7);
    const kn = seg(t,10.5,10.95)*(1-seg(t,12.35,12.6)), sit = t > 20 ? 1 : 0, q = P.parts; if (kn > 0){ P.g.position.y -= .42*kn; P.g.rotation.x = .16*kn; q.right_leg.rotation.x = 1.35*kn; q.left_leg.rotation.x = -.95*kn; q.right_arm.rotation.x = -.95*kn*seg(t,11.1,11.6); q.left_arm.rotation.x = -.5*kn; }
    if (sit){ P.g.position.y -= .62; q.right_leg.rotation.set(-1.45,.14,0); q.left_leg.rotation.set(-1.4,-.18,0); q.right_arm.rotation.x = -.45; q.left_arm.rotation.x = -.4; q.body.rotation.y = 0; } else { q.right_leg.rotation.y = q.left_leg.rotation.y = 0; }
    P.swing(t, 13.02, 1.1); if (t > 14 && t < 15.36){ q.left_arm.rotation.x = -.5; q.right_arm.rotation.x = -.6; } if (gone && t < 16.25){ q.left_arm.rotation.z = -1.1; q.right_arm.rotation.z = 1.1; q.right_leg.rotation.x = -.4; } if (t > 16.7 && t < 17.7){ q.right_arm.rotation.x = -.9 + Math.sin(t*13)*.25; q.left_arm.rotation.x = -.9 - Math.sin(t*13)*.25; }
    P.g.visible = t > 5 && !(t > 15.36 && t < 15.86);
    // ---- threads of the weave, the woven block, dust in the light
    const wv = t > 6.7 && t < 9.2 || t > 18.8, wp = b.ready ? b.wpos('head') : low(b); X.th.forEach((m, i) => { m.visible = false; if (wv){ const s = t*3.1 + i*1.6; m.set(wp, V3(Math.sin(s)*.22, .25+((t*.7+i*.27)%1)*.6, Math.cos(s)*.1+.2), .35+.3*Math.sin(t*9+i*2)); } }); const sb = t-8.9; X.stab.visible = sb > 0; X.stab.scale.setScalar(1 + (sb > 0 ? .12*Math.exp(-sb*6)*Math.cos(sb*16) : 0));
    if (wv) X.pour('wv', 9, k => X.emit('end_rod', V3(0,.55,.15), {n:k, r:.45, v:[0,.3,0], sp:.25, size:.1, life:.8, col:'#a8dcff'}));
    if (a.cur === 'chew' || c.cur === 'chew') X.pour('ch', 5, k => { const h = (t > 20 ? c : a).wpos('head'); X.bits('chorus_plant', h, 1, {sp:.9, up:.3}); X.emit('portal', h, {n:k, r:.12, v:[0,-.4,0], sp:.3, size:.09, life:.6}); });
    if (t > 14 && t < 15.5) X.pour('sw', 46, k => [a,b,c].forEach(A => X.emit('portal', low(A,.3), {n:Math.ceil(k/3), r:.75, shell:true, v:[0,0,0], sp:-1.2, size:.13, life:.5}))); X.puffl.intensity = seg(t,14,15.2)*(1-seg(t,15.6,16.2))*.35; X.puffl.position.set(.3,.9,1.2); X.puffl.color.set('#c58cff'); if (t > 21.9 && t < 25.2){ X.puffl.position.set(1.3,.8,.9); X.puffl.intensity = .7; X.puffl.color.set('#ffd2a8'); }
    X.hv.intensity = .55 + Math.sin(t*2.1)*.08 + .7*Math.exp(-Math.abs(t-22.0)*3) + .6*Math.exp(-Math.abs(t-25.3)*3);
    X.a = low(a,.2); X.b = low(b,.2); X.cc = low(c,.2); X.n = low(n,.13); X.pc = P.g.position.clone().add(V3(0,1.15,0)); X.nh = n.ready ? n.wpos('head') : X.n;
  },
  shots:[[0, {on:X => X.a.clone().lerp(X.b,.4).add(V3(0,.08,0)), at:(X,t,u) => V3(2.3-u*.7,.42,5.0-u*.3), fov:44, follow:5, focus:X => X.a.clone().lerp(X.b,.35), dof:.9}],
    [2.1, {on:X => X.n.clone().add(V3(-.35,.1,-.1)), at:(X,t,u) => V3(1.6+u*.1,.42,4.6), fov:42, follow:9, dof:.9}],
    [3.65, {on:X => X.a.clone().add(V3(.05,.35,0)), at:(X,t,u) => V3(1.75-u*.3,1.35+u*.35,1.75), fov:46, fov2:38, dof:.9, follow:5}],
    [6.45, {on:X => V3(-.3,.48,.35), at:(X,t,u) => V3(-1.75+u*.5,.55+u*.1,1.75), fov:44, fov2:38, focus:X => V3(-.4,.4,.4), dof:.8}],
    [9.3, {on:X => X.pc.clone().lerp(V3(.4,.6,.8),.5), at:(X,t,u) => V3(3.9-u*.4,1.0,3.6-u*.6), fov:50, follow:5, dof:.5}],
    [10.95, {on:X => X.n.clone().lerp(X.pc,.48), at:(X,t,u) => V3(1.95-u*.2,.42,4.1-u*.2), fov:50, focus:(X,t) => X.n.clone().lerp(X.pc.clone().add(V3(0,.1,0)), seg(t,11.85,12.15)), dof:1}],
    [12.5, {on:X => V3(.3,1.25,.8), at:(X,t,u) => V3(2.5,1.5,-1.1), fov:50, dof:.6}],
    [13.65, {on:X => V3(.35,.72,1.15), at:(X,t,u) => V3(3.4-u*.3,.8,-1.0+u*.2), fov:52, fov2:46, dof:.5}],
    [15.1, {on:X => V3(.25,.85,1.4), at:(X,t,u) => V3(3.6,2.3,4.6), fov:52, dof:.4}],
    [15.95, {on:X => X.pc.clone().add(V3(.1,.05,0)), at:(X,t,u) => V3(-3.1,X.py+1.3,2.4).lerp(V3(-3.3,X.py+1.4,2.7),u), fov:50, follow:7, dof:.8}],
    [18.45, {on:X => X.a.clone().add(V3(.1,.2,-.2)), at:(X,t,u) => V3(-.35+u*.5,.5+u*.1,2.2-u*.6), fov:48, follow:4, dof:.8}],
    [21.95, {on:X => X.nh.clone().add(V3(.05,.1,0)), at:(X,t,u) => V3(1.55,.42,1.05-u*.1), fov:42, fov2:36, dof:1, follow:6}],
    [25.2, {on:X => V3(.3,.85,.35), at:(X,t,u) => V3(-3.9-u*.5,1.15+u*.35,3.75+u*.3), fov:50, dof:.4}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.7,'A colony, off to work.'],[3.8,'They work chorus as bees work flowers.'],[6.6,'Hive Crawlers weave it stable.'],[9.5,'They mean you no harm.'],[12.9,'But hurt one'],[14.0,'and the whole colony swells.'],[15.2,'Puff.'],[16.3,'You are somewhere else, unhurt.'],[18.8,'And they go back to work.'],[22.4,''],[25.6,'Best to just watch.'],[27.6,'']],
  cues:[[.5,X => X.snd('chorus_crawler/ambient')],[2.6,X => X.snd('chorus_crawler/ambient',.5,1.35)],[5,X => X.snd('chorus_crawler/nibble')],[6.0,X => X.snd('chorus_crawler/nibble')],[6.7,X => X.snd('chorus_crawler/weave')],[8.9,X => { X.snd('chorus_crawler/gather',.8); X.emit('end_rod', V3(0,.55,.1), {n:20, r:.5, shell:true, v:[0,.4,0], sp:.8, size:.13, life:.9, col:'#bfe6ff'}); X.flash(V3(-.3,.8,1),'#bfe0ff',.6,.4); }],[11.8,X => X.snd('chorus_crawler/ambient',.6,1.4)],
    [13.15,X => { X.snd('chorus_crawler/hurt'); X.shake(.5); X.emit('crit', X.a, {n:8, sp:2.4, v:[0,1,0], size:.15, life:.45, g:5}); X.bits('chorus_plant', X.a, 5, {sp:2}); }],[13.56,X => X.emit('poof', V3(.95,.1,.55), {n:8, flat:true, v:[0,.25,0], sp:1.1, r:.2, size:.28, life:.6, col:'#d9d6ae', add:false, op:.6})],[14.05,X => X.snd('chorus_crawler/swell')],
    ...[15.22,15.38,15.54].map((q, i) => [q, X => { const A = X.C[i]; if (i === 0) X.snd('chorus_crawler/puff'); X.shake(.7); X.emit('reverse_portal', low(A,.4), {n:26, r:.4, sp:3.2, v:[0,.6,0], drag:2.4, size:.3, life:1.1}); X.emit('dragon_breath', low(A,.3), {n:12, r:.3, flat:true, sp:2.6, v:[0,.4,0], drag:2, size:.6, life:.9, grow:1, col:'#d08cff', op:.4}); X.flash(low(A,.9),'#d8a8ff',.25,.4); }]),
    [15.36,X => X.emit('portal', V3(0,1,2.6), {n:26, r:.6, sp:1.6, v:[0,.2,0], size:.22, life:.8})],[15.98,X => X.emit('reverse_portal', V3(-5,X.py+1.8,5), {n:26, r:.6, sp:1.8, v:[0,.2,0], size:.22, life:.9})],[16.2,X => { X.shake(.3); X.emit('poof', V3(-5,X.py+.1,5), {n:10, flat:true, v:[0,.25,0], sp:1.4, r:.2, size:.34, life:.6, col:'#d9d6ae', add:false, op:.6}); }],
    [18.8,X => X.snd('chorus_crawler/weave',.7)],[21.35,X => X.snd('chorus_crawler/gather')],[22,X => X.emit('end_rod', V3(2,.7,-1.4), {n:10, r:.3, v:[0,.5,.3], sp:.4, size:.12, life:1, col:'#ffd9a0'})],[22.6,X => X.snd('chorus_crawler/ambient',.7,1.4)],[25.3,X => { X.snd('chorus_crawler/gather',.7,1.2); X.emit('end_rod', V3(2,.7,-1.4), {n:8, r:.3, v:[0,.5,.3], sp:.4, size:.1, life:1, col:'#ffd9a0'}); }],[26.2,X => X.snd('chorus_crawler/nibble',.6)]], more:[{
  // ---- the second part: a young one is born, they climb and feed, play and doze, and what is left when one dies
  dur:25, uses:X => [...X.C, X.P],
  set(X){ X.fl = X.P.hold('chorus-flower'); X.lit = window.TR.dropped(X, 'chorus-litter'); X.lit2 = window.TR.dropped(X, 'popped-chorus'); },
  upd(t, X){
    const P = X.P, [a,b,c,n] = X.C, O = V3(), eye = V3(P.g.position.x,1.1,P.g.position.z); X.stab.visible = t > 0; X.stab.scale.setScalar(1); X.th.forEach(m => m.visible = false); X.puffl.intensity = 0; X.hv.intensity = .6+Math.sin(t*2.1)*.08; a.g.visible = b.g.visible = true; c.g.visible = t < 24.2; n.g.visible = t > 4.4; [a,b,c].forEach(A => A.hurt(0));
    // ---- two are fed a flower each, meet, and a nymph unfolds between them
    const m0 = V3(1.75,0,2.35); X.go(a, [[0,2.6,0,1.2],[2.6,2.6,0,1.2],[3.6,2.0,0,1.9],[7.4,2.0,0,1.9],[8.4,.35,0,.5]], t, t < 2.6 ? eye : t < 7.4 ? m0 : O, 7); X.go(b, [[0,.6,0,3.2],[2.6,.6,0,3.2],[3.6,1.35,0,2.75],[8.2,1.35,0,2.75],[9.6,-.8,0,1.5],[25,-.8,0,1.5]], t, t < 2.6 ? eye : t < 8.2 ? m0 : V3(-3,0,3), 7);
    b.seq2([[0,'idle_scan'],[2.0,'idle_tap',1.4],[2.6,'walk'],[3.6,'greet'],[4.8,'idle_settle'],[8.2,'walk'],[9.6,'idle_settle'],[13.2,'doze_in'],[15.2,'doze'],[19.4,'perk'],[20.0,'idle_scan',1.6]], t, .2);
    // ---- the first climbs back up the stalk and hangs there feeding
    if (t < 8.4) a.seq2([[0,'idle_scan'],[1.4,'idle_tap',1.4],[2.6,'walk'],[3.6,'greet'],[4.8,'idle_settle'],[7.4,'walk']], t, .2); else { X.stem(a, lerp(.5,2.2,seg(t,8.4,10.6)), .55 + seg(t,8.4,10.6)*.5, 1, Math.sin(t*.9)*.1); a.seq2([[8.4,'climb'],[10.6,'cling'],[11.3,'cling_chew'],[15.5,'cling'],[17.5,'cling_chew']], t, .2); X.lay(a); }
    // ---- the nymph: unfolds, looks up at them, tumbles about by itself
    X.go(n, [[4.4,1.75,0,2.35],[12.6,1.75,0,2.35],[13.4,.9,0,2.5],[14.8,.9,0,2.5],[15.4,.3,0,2.0],[25,.3,0,2.0]], t, t < 7 ? V3(2.2,0,1.4) : t < 9 ? eye : t < 12.6 ? V3(1.2,0,4) : V3(-.8,0,1.5), 9); n.seq2([[4.4,'hatch'],[5.8,'look_up'],[8.3,'idle_tap',1.6],[10.0,'idle_scan',1.6],[12.6,'scurry'],[13.4,'play'],[14.8,'scurry'],[15.4,'greet'],[16.6,'play'],[18.6,'idle_settle']], t, .16);
    // ---- the third: swollen with fruit, struck too hard
    const far = V3(3.6,0,3.4); X.go(c, [[0,4.6,0,-.4],[16,4.6,0,-.4],[17.2,3.6,0,1.6],[25,3.6,0,1.6]], t, eye, 7); c.seq2([[0,'groom'],[15.9,'walk'],[17.2,'idle_scan'],[20.0,'hurt'],[20.5,'death']], t, .12); c.hurt(t > 20 && t < 20.35 || t > 20.5 && t < 20.9 ? 1 : 0); c.g.visible = t < 22; X.lit(t, 22, V3(3.45,0,1.7)); X.lit2(t, 22.1, V3(3.95,0,1.35));
    // ---- the player: kneels with a flower, sits back, and later is the one with the sword arm
    const PK = [[0,2.6,0,3.7],[3.0,2.6,0,3.7],[3.6,3.1,0,4.2],[17.4,3.1,0,4.2],[18.6,3.9,0,3.1],[25,3.9,0,3.1]], q = P.parts, kn = (1-seg(t,3.0,3.3)); P.path(PK, t); P.g.visible = t < 13 || t > 17; P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0; P.g.rotation.y = X.trn(P, yaw(P.g.position, t < 1.7 ? low(a) : t < 17.6 ? (t < 3.2 ? low(b) : m0) : low(c)), 8); X.gz(P, t < 1.7 ? low(a,.2) : t < 3.2 ? low(b,.2) : t < 13 ? low(n,.1) : low(c,.2));
    if (kn > 0){ P.g.position.y -= .42*kn; P.g.rotation.x = .16*kn; q.right_leg.rotation.x = 1.35*kn; q.left_leg.rotation.x = -.95*kn; q.right_arm.rotation.x = -.95*kn - .3*Math.max(0,Math.sin(t*3.6)); q.left_arm.rotation.x = -.5*kn; } X.fl.visible = t < 2.7; P.swing(t, 19.87, 1.1); P.swing(t, 20.4, 1.1);
    if (a.cur === 'cling_chew') X.pour('ch', 5, k => { const h = a.wpos('head'); X.bits('chorus_plant', h, 1, {sp:.9, up:.3}); X.emit('portal', h, {n:k, r:.12, v:[0,-.4,0], sp:.3, size:.09, life:.6}); });
    if (t > 17 && t < 20.4) X.pour('fr', 7, k => X.emit('end_rod', low(c,.3), {n:k, r:.45, shell:true, v:[0,.3,0], sp:.2, size:.09, life:.7, col:'#f0b8ff'}));
    X.a = low(a,.2); X.b = low(b,.2); X.cc = low(c,.25); X.n = low(n,.13); X.pc = P.g.position.clone().add(V3(0,1.0,0)); X.nh = n.ready ? n.wpos('head') : X.n;
  },
  shots:[
    [0, {on:X => X.pc.clone().lerp(X.a,.5).lerp(X.b,.3).add(V3(0,-.15,0)), at:(X,t,u) => V3(-.7+u*.3,.85,.6), fov:50, dof:.5, follow:4}],
    [3.3, {on:X => V3(1.72,.22,2.35), at:(X,t,u) => V3(3.0-u*.3,.55,3.7-u*.3), fov:42, dof:.9}],
    [5.9, {on:X => X.nh.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(2.55-u*.1,.42,3.25-u*.1), fov:40, fov2:35, dof:1.1}],
    [8.3, {on:X => X.a.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(2.2-u*.2,1.0+u*.9,1.9), fov:48, follow:4, dof:.8}],
    [12.9, {on:X => X.n.clone().lerp(X.b,.35).add(V3(0,.05,0)), at:(X,t,u) => V3(1.5-u*.3,.5,4.0-u*.3), fov:42, follow:5, dof:.9}],
    [17.0, {on:X => X.cc.clone().lerp(X.pc,.35), at:(X,t,u) => V3(1.6+u*.2,.9,3.7), fov:48, follow:5, dof:.6}],
    [21.9, {on:X => V3(3.65,.35,1.55), at:(X,t,u) => V3(2.3+u*.2,.7,3.1-u*.2), fov:42, dof:.9}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.5,'A Chorus Flower each,'],[3.0,'and there is a nymph.'],[7.6,''],[9.0,'Grown ones climb, cling and feed.'],[13.2,'The young play. The old doze.'],[17.2,'One that glows is carrying fruit.'],[20.4,'Killed, it leaves that, and Chorus Litter.'],[24.4,'']],
  cues:[[.7,X => X.snd('chorus_crawler/ambient',.8)],[1.5,X => { X.snd('chorus_crawler/nibble'); X.emit('heart', X.a.clone().add(V3(0,.4,0)), {n:4, r:.3, v:[0,.7,0], sp:.3, size:.2, life:1, add:false}); }],[2.5,X => { X.snd('chorus_crawler/nibble',1,1.1); X.emit('heart', X.b.clone().add(V3(0,.4,0)), {n:4, r:.3, v:[0,.7,0], sp:.3, size:.2, life:1, add:false}); }],[4.4,X => { X.snd('chorus_crawler/gather',.8,1.2); X.emit('heart', V3(1.75,.5,2.35), {n:7, r:.45, v:[0,.7,0], sp:.5, size:.22, life:1.1, add:false}); X.flash(V3(1.75,.8,2.6),'#ffc8f0',.5,.5); }],[6.2,X => X.snd('chorus_crawler/ambient',.6,1.5)],[9,X => X.snd('chorus_crawler/step',.8)],[9.8,X => X.snd('chorus_crawler/step',.8)],[11.6,X => X.snd('chorus_crawler/nibble')],[12.4,X => X.snd('chorus_crawler/nibble',.8)],[13.6,X => X.snd('chorus_crawler/hop',.6,1.3)],[16.7,X => X.snd('chorus_crawler/ambient',.6,1.5)],
    ...[20,20.5].map((a,i) => [a, X => { X.snd(i ? 'chorus_crawler/death' : 'chorus_crawler/hurt'); X.shake(.4); X.emit('crit', X.cc, {n:8, sp:2.6, v:[0,1.2,0], size:.17, life:.45, g:5}); }]),[21.95,X => X.emit('poof', V3(3.6,.25,1.6), {n:14, r:.4, v:[0,.5,0], sp:.8, size:.36, life:.8, col:'#f0dcf4', add:false, op:.7})]]
  },
{
  // ---- the third part: a crafted hive cuts Sugar Cane and Bamboo over the lowest block, and what it cuts goes into a barrel or chest that touches it (crawler/ChorusCrawler.cut, ChorusHiveBlockEntity)
  dur:23.5, dips:[18.2], uses:X => [X.C[0], X.C[1], X.P],
  set(X){ const Q = X.Q = 1200, put = (x, y, z, b) => X.put(Q+x, y, z, b); SET.isle(X, 13, {x:Q, hill:2.4, flat:8, deep:7, seed:19, top:n => n < .16 ? 'worn_end_stone' : 'end_stone'}); SET.far(X, [[Q-24,-4,-30,9],[Q+26,3,-38,11],[Q+3,-8,-52,12]]);
    for (let x=-5;x<=-2;x++) for (let z=-2;z<=2;z++) put(x, 0, z, x === -4 && Math.abs(z) < 2 ? 'water' : 'grass_block'); for (let z=-1;z<=1;z++) put(-4, -1, z, 'dirt'); X.cane = []; for (const [x,z,h] of [[-3,-1,3],[-3,0,3],[-3,1,3],[-5,-1,2],[-5,0,3],[-5,1,1]]) for (let y=1;y<=h;y++) if (x === -3 && z >= 0) X.cane.push({z, y, m:X.blk('sugar_cane', Q+x, y-.5, z)}); else put(x, y, z, 'sugar_cane'); for (const c of X.cane) c.m.traverse(m => { m.castShadow = m.receiveShadow = true; });
    put(-5, 1, 2, 'short_grass'); put(2, 1, 0, 'barrel'); put(2, 2, 0, 'chorus_hive'); SET.chorus(X, Q+6, -5, 1.1); SET.chorus(X, Q-8, -6, .9); for (const [x,z,b] of [[4,-2,'breathbloom'],[3,-3,'grove_sprout'],[-1,-4,'grove_sprout'],[4,3,'chorus_litter'],[-7,2,'grove_sprout'],[0,-5,'domain_coral'],[5,1,'grove_sprout']]) if (X.has(Q+x,0,z) && !X.has(Q+x,1,z)) put(x, 1, z, b);
    X.sc = [0,1].map(() => { const g = window.WK.itemModel('sugar-cane', .6); g.position.set(0,0,-3.84); g.rotation.z = Math.PI/2; g.traverse(m => { m.castShadow = true; }); return g; }); X.ps = X.P.hold('sugar-cane', .045); X.fresh.push({back(){ X.sc.forEach(g => { g.visible = false; }); X.fl.visible = X.ps.visible = false; X.C[0].g.scale.set(1,1,1); X.C[1].g.scale.set(1,1,1); X.C[1].g.visible = true; }, draw(){}}); // only in this part: a jump back to another finds them empty-jawed and whole
     X.hl3 = X.lamp(V3(Q+1,2.2,1.4), '#ffb46a', 0, 5); },
  upd(t, X){
    const Q = X.Q, P = X.P, [a,b] = X.C, late = t >= 18.2, cut = [5.0,6.1], home = [10.6,13.0]; X.stab.visible = false; X.th.forEach(m => m.visible = false); X.puffl.intensity = 0; X.hv.intensity = .5; X.fl.visible = false; X.hl3.intensity = .35 + .6*home.reduce((s, h) => s + Math.exp(-Math.abs(t-h)*3), 0); a.hurt(0); b.hurt(0);
    X.C.slice(0, 2).forEach((A, i) => { if (A.ready && !X.sc[i].parent) A.bone('head').add(X.sc[i]); X.sc[i].visible = !late && t > cut[i]; });
    X.cane.forEach(c => { c.m.visible = late || c.y === 1 || t < cut[c.z]; });
    // each walks out, bites its stalk off from the ground beside it, takes it home up the barrel and in
    const trip = (A, i, K, z, off) => { const up = home[i]-1.6, n = V3(-1,0,0), face = V3(Q-3,.3,z); A.g.scale.set(1,1,1); if (t < up){ X.go(A, K, t, t < cut[i]+.2 ? face : null, 7); A.g.rotation.x = A.g.rotation.z = 0; } else { A.onWall = true; const h = seg(t, home[i]-.25, home[i]+.1), y = .5*seg(t, up, up+.3) + .7*cl((t-up-.2)/1.2); A.orient(n, V3(0,1,0)); A.g.quaternion.slerp(new TH.Quaternion().setFromEuler(new TH.Euler(0, Math.PI/2, 0)), Math.max(h, 1-seg(t, up, up+.3))); A.g.position.set(lerp(Q+.55, Q+1.5, seg(t, up, up+.3))-.12*Math.sin(h*Math.PI)+.5*seg(t, home[i], home[i]+.55), y+.05*h, off); A.g.scale.set(1, 1, 1-.85*seg(t, home[i]+.05, home[i]+.55)); A.hd = Math.PI/2; }
      A.seq2([[0,'walk',1.05],[K[1][0],'chew'],[cut[i]+.15,'walk',1.05],[up,'climb']], t, .15); if (t >= up) X.lay(A); A.g.visible = t < home[i]+.5; };
    if (!late){ trip(a, 0, [[0,Q+.7,0,.15],[3.1,Q-2.05,0,0],[cut[0]+.2,Q-2.05,0,0],[cut[0]+.7,Q-1.7,0,.12],[home[0]-1.6,Q+.55,0,.05]], 0, .05); trip(b, 1, [[0,Q+.9,0,1.9],[3.7,Q-2.05,0,1.05],[cut[1]+.2,Q-2.05,0,1.05],[cut[1]+.7,Q-1.7,0,1.15],[home[1]-1.6,Q+.55,0,.1]], 1, 0); }
    else { const u = t-18.2; X.go(a, [[0,Q+.2,0,.3],[2.9,Q-2.05,0,0],[9,Q-2.05,0,0]], u, V3(Q-3,.3,0), 7); X.go(b, [[0,Q+1.1,0,1.4],[4.0,Q-2.05,0,1.05],[9,Q-2.05,0,1.05]], u, V3(Q-3,.3,1), 7); [a,b].forEach(A => { A.g.rotation.x = A.g.rotation.z = 0; A.g.scale.set(1,1,1); A.g.visible = true; }); a.seq2([[18.2,'walk',1.05],[21.1,'chew']], t, .15); b.seq2([[18.2,'walk',1.05],[22.2,'chew']], t, .15); }
    // the one whose barrel it is
    P.path([[0,Q-.6,0,5.0],[13.2,Q-.6,0,5.0],[15.0,Q+.85,0,1.25],[18.199,Q+.85,0,1.25],[18.2,Q+3.4,0,3.4],[40,Q+3.4,0,3.4]], t); P.g.visible = t > 12.6; P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0; const B = V3(Q+2,.7,0); if (t > 14.8) P.g.rotation.y = late ? yaw(P.g.position, V3(Q-2,0,.5)) : yaw(P.g.position, B); X.gz(P, late ? low(a,.2) : t < 16.6 ? B : V3(Q+1.6,1.2,1), 8);
    P.sneak = 0; P.parts.right_arm.rotation.x = lerp(P.parts.right_arm.rotation.x, -1.15, late ? 0 : seg(t,15.0,15.4)*(1-.35*seg(t,16.2,16.7))); X.ps.visible = t > 16.0;
    if (!late) for (const [A, i] of [[a,0],[b,1]]) if (t > [3.2,3.9][i] && t < cut[i]) X.pour('sg'+i, 7, k => X.bits('sugar_cane', V3(Q-2.8,1.05,i), 1, {sp:.8, up:.4}));
    X.a = low(a,.2); X.b = low(b,.2); X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.nh = a.ready ? a.wpos('head') : X.a; },
  shots:[
    [0, {on:X => V3(X.Q-.8,1.05,.2), at:(X,t,u) => V3(X.Q+.9-u*.4,1.7,6.8-u*.6), fov:48, dof:.4}],
    [3.2, {on:X => X.nh.clone().add(V3(-.1,.35,.2)), at:(X,t,u) => V3(X.Q-.75-u*.1,1.15,2.9-u*.2), fov:46, dof:.8, follow:4}],
    [6.4, {on:X => X.a.clone().add(V3(.15,.15,0)), at:(X,t,u) => X.a.clone().add(V3(1.35,.5,1.9)), fov:42, dof:.9, follow:7}],
    [8.7, {on:X => V3(X.Q+1.5,1.15,.1), at:(X,t,u) => V3(X.Q-.6+u*.2,1.5,3.0-u*.2), fov:46, dof:.7}],
    [13.2, {on:X => V3(X.Q+1.3,1.15,.7), at:(X,t,u) => V3(X.Q+3.5-u*.2,1.5,3.4-u*.2), fov:52, dof:.5}],
    [18.2, {on:X => V3(X.Q-.7,1.1,.6), at:(X,t,u) => V3(X.Q+.2+u*.4,2.0,7.2+u*.6), fov:50, dof:.3}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.5,'A crafted hive has other work.'],[3.3,'They cut Sugar Cane and Bamboo,'],[5.2,'over the lowest block,'],[7.0,'and carry it home.'],[9.6,'A barrel that touches the hive is where it goes.'],[13.0,''],[15.2,'All of it is yours.'],[18.6,'What is left grows, and they come again.'],[23.0,'']],
  cues:[...[.6,1.4,2.2,6.9,7.7,8.5,18.8,19.6,20.4].map(k => [k, X => X.snd('chorus_crawler/step',.7)]),[3.4,X => X.snd('chorus_crawler/nibble')],[4.3,X => X.snd('chorus_crawler/nibble',.9,1.1)],[5.5,X => X.snd('chorus_crawler/nibble',.7,.95)],
    ...[0,1].map(i => [[5.0,6.1][i], X => { X.snd('grove_sprout/break'); for (const y of [2,3]) X.bits('sugar_cane', V3(X.Q-3,y-.6,i), 9, {sp:2, up:1.6}); }]),...[10.7,13.1].map(k => [k, X => { X.snd('chorus_crawler/gather',.8); X.emit('end_rod', V3(X.Q+1.35,1.6,.1), {n:9, r:.3, v:[-.3,.5,0], sp:.4, size:.11, life:1, col:'#ffd9a0'}); }]),[11.5,X => X.snd('bone_plume/step',.6,.7)],[15.5,X => X.snd('bone_plume/step',.9,.7)],[16.1,X => X.snd('grove_sprout/step',.9)],[21.3,X => X.snd('chorus_crawler/nibble',.8)],[22.4,X => X.snd('chorus_crawler/ambient',.7)]]
}, {
  // ---- a Vaulter Husk used on a crafted hive, and what its Crawlers make of a plant: stable or unstable block by block, then its ripe buds charged (chorus/ChargedChorus)
  dur:25.6, uses:X => [X.C[0], X.C[1], X.P],
  set(X){ const O = X.HX = 1500, WK = window.WK, put = (x, y, z, b) => X.put(O+x, y, z, b); SET.isle(X, 16, {x:O, hill:2.4, flat:10, deep:8, seed:27, top:n => n < .16 ? 'worn_end_stone' : 'end_stone'}); SET.far(X, [[O-24,-4,-32,9],[O+26,3,-40,11],[O+3,-8,-54,12]]); put(-3, 1, 0, 'chorus_hive'); put(6, 1, -4, 'chorus_hive'); SET.chorus(X, O-8, -6, .9); SET.chorus(X, O+10, -8, 1.1);
    for (const [x,z,b] of [[-5,-2,'chorus_litter'],[-1,-3,'grove_sprout'],[2,-2,'chorus_litter'],[-4,3,'grove_sprout'],[7,-1,'breathbloom'],[1,-5,'domain_coral'],[-6,1,'grove_sprout'],[7,-5,'domain_coral']]) if (X.has(O+x,0,z) && !X.has(O+x,1,z)) put(x, 1, z, b);
    // a plant a block at a time: each cell stands there plain and turned, a bud also ripe and charged. Its buds are the last two cells
    const plant = (x, z, kind, cells) => { const all = new Map(cells.map(c => [c.slice(0,3).join(','), {x:c[0], y:c[1], z:c[2], k:c[3] || 'p'}])), one = (c, type) => { const g = new TH.Group(), cv = new WK.CVB(type); let n = 0; cv.c = {has:k => all.has(k), values:() => n++ ? [c] : all.values()}; cv.build(g); g.traverse(m => { m.castShadow = m.receiveShadow = true; }); g.position.set(O+x, -.5, z); X.s.add(g); g.visible = false; return g; }, name = kind === 'stable' ? 'stabilised' : 'unstable';
      const bud = (c, st) => { const g = new TH.Group(); X.blk(`${name}_chorus_flower${st}`, O+x+c.x, c.y-.5, z+c.z, {g}); X.s.add(g); g.visible = false; return g; };
      return {p:V3(O+x,0,z), cells:[...all.values()].map(c => ({c, at:V3(O+x+c.x, c.y-.5, z+c.z), v:[one(c, 'plain'), ...(c.k === 'f' ? [bud(c, ''), bud(c, '_ripe'), bud(c, '_charged')] : [one(c, kind)])]}))}; };
    X.p1 = plant(0, 0, 'stable', [[0,1,0],[0,2,0],[1,2,0],[0,3,0,'f'],[1,3,0,'f']]); X.p2 = plant(4, -3, 'unstable', [[0,1,0],[0,2,0],[0,3,0],[-1,3,0],[0,4,0,'f'],[-1,4,0,'f']]);
    X.tw = {p1:[8.3,9.0,9.7,10.3,10.9], c1:[14.9,15.7], p2:[9.4,10.6,11.9,12.7,13.4,13.9], c2:[15.3,16.3]};
    X.vh = WK.itemModel('vaulter-husk', .6); X.vh.position.set(0,.4,-4.4); X.vh.rotation.z = Math.PI/2; X.hh = X.P.hold('vaulter-husk'); X.cf = X.P.hold('charged-stable-fruit'); X.fresh.push({back(){ X.vh.visible = X.hh.visible = X.cf.visible = false; X.C[0].g.scale.set(1,1,1); X.C[0].g.visible = X.C[1].g.visible = true; }, draw(){}});
    X.gl1 = X.lamp(V3(O+.5,2.9,.7), '#8fe4ff', 0, 5); X.gl2 = X.lamp(V3(O+3.5,3.7,-2.3), '#ff8fd4', 0, 5); X.hl9 = X.lamp(V3(O-2.6,1.6,1), '#ffb46a', 0, 5); },
  upd(t, X){
    const O = X.HX, P = X.P, [a,b] = X.C, w = X.tw; X.stab.visible = false; X.puffl.intensity = 0; X.hv.intensity = .5; X.fl.visible = false; a.hurt(0); b.hurt(0); a.still = b.still = false;
    // which state each block of a plant is in, with a small squash as it turns
    const show = (pl, T, C, pick=[]) => { let ch = 0; pl.cells.forEach((q, i) => { const f = q.c.k === 'f' ? i - (pl.cells.length - C.length) : -1; let st = t < T[i] ? 0 : 1, at = T[i]; if (f >= 0 && t > 13.0+f*.3){ st = 2; at = 13.0+f*.3; } if (f >= 0 && t > C[f]){ st = 3; at = C[f]; } if (f >= 0 && t > (pick[f] ?? 99)){ st = 1; at = pick[f]; } if (st === 3) ch++; q.v.forEach((m, k) => { m.visible = k === st; }); }); return ch; };
    const GOT = [18.3,19.0], c1 = show(X.p1, w.p1, w.c1, GOT), c2 = show(X.p2, w.p2, w.c2); X.gl1.intensity += ((.32*c1) - X.gl1.intensity)*(X.dt ? 1-Math.exp(-X.dt*6) : 1); X.gl2.intensity += ((.32*c2) - X.gl2.intensity)*(X.dt ? 1-Math.exp(-X.dt*6) : 1); X.hl9.intensity = .3 + .7*Math.exp(-Math.abs(t-2.7)*2.5);
    // the one that comes out for the husk: takes it in its jaws, chews it beside the hive, and is off to weave
    if (a.ready && !X.vh.parent) a.bone('head').add(X.vh); X.vh.visible = t > 2.75 && t < 5.75; X.vh.scale.setScalar(.62*(1-.55*(Math.floor(cl((t-3.9)/1.8)*4)/4)));
    const ka = [[2.6,O-2.6,0,.2],[3.5,O-1.75,0,.75],[5.9,O-1.75,0,.75],[7.4,O-.45,0,.62],[13.0,O-.45,0,.62],[14.0,O-.1,0,.8],[16.6,O-.1,0,.8],[17.6,O-1.5,0,1.1],[40,O-1.5,0,1.1]]; X.go(a, ka, t, t < 7 ? V3(O-.9,0,2.4) : t < 17.4 ? X.p1.p : V3(O+3,0,2), 8); a.g.rotation.x = a.g.rotation.z = 0; a.g.scale.setScalar(lerp(.15, 1, seg(t,2.55,3.05))); a.g.visible = t > 2.55;
    a.seq2([[2.5,'walk',1.1],[3.6,'chew'],[5.8,'walk',1.4],[7.4,'weave',2],[13.0,'walk'],[14.0,'weave',1.6],[16.6,'walk'],[17.6,'idle_scan']], t, .18);
    X.stem(b, lerp(.45, 1.9, seg(t,8.5,13.4)), .75, 1, Math.sin(t*.9)*.12); b.g.position.add(X.p2.p); b.seq2([[0,'walk'],[8.9,'chew'],[17,'groom']], t, .2); X.lay(b); b.g.visible = true;
    // threads from the weaver to the block it is on
    const next = (T, C) => [...T, ...C].findIndex(q => t < q), n1 = next(w.p1, w.c1), on1 = t > 7.5 && t < 11 || t > 14 && t < 15.8, n2 = next(w.p2, w.c2), on2 = t > 8.9 && t < 14 || t > 14.4 && t < 16.4, spot = (pl, T, n) => n < 0 ? pl.cells[0].at : pl.cells[n < T.length ? n : n - T.length + pl.cells.length - 2].at, s1 = spot(X.p1, w.p1, n1), s2 = spot(X.p2, w.p2, n2);
    X.th.forEach((m, i) => { const two = i > 1, on = two ? on2 : on1, A = two ? b : a, to = two ? s2 : s1; m.visible = false; if (on && A.ready){ const s = t*4 + i*2.4; m.set(A.wpos('head'), to.clone().add(V3(Math.sin(s)*.28, Math.sin(s*.7+i)*.3, .28+Math.cos(s)*.06)), .5+.35*Math.sin(t*9+i*2)); m.visible = true; } });
    if (on1) X.pour('w1', 12, n => X.emit('end_rod', s1, {n, r:.45, v:[0,.25,0], sp:.25, size:.09, life:.7, col:'#a8e4ff'})); if (on2) X.pour('w2', 12, n => X.emit('end_rod', s2, {n, r:.45, v:[0,.25,0], sp:.25, size:.09, life:.7, col:'#ff9ada'}));
    if (t > 3.7 && t < 5.7) X.pour('hc', 16, n => X.emit('crit', a.wpos('head'), {n, r:.12, sp:1.1, v:[0,.7,0], size:.09, life:.5, g:5, col:'#d9a2e6', add:false}));
    // the one whose hive it is: gives the husk, watches, picks both, and holds the fruit to its mouth: ahead, and ahead again
    const EAT = [20.3,21.9], BL = [21.1,22.7], k = [[0,O-4.2,0,4.4],[1.7,O-2.8,0,1.75],[3.0,O-2.8,0,1.75],[4.2,O-3.3,0,2.7],[16.4,O-3.3,0,2.7],[17.9,O+.55,0,1.35],[19.3,O+.55,0,1.35],[20.0,O+.8,0,2.0],[BL[0]-.001,O+.8,0,2.0],[BL[0],O+4.6,0,2.35],[BL[1]-.001,O+4.6,0,2.35],[BL[1],O+8.4,0,2.7],[40,O+8.4,0,2.7]]; P.path(k, t); P.g.visible = !BL.some(q => t > q-.02 && t < q+.06); P.g.rotation.order = 'YXZ'; P.g.rotation.x = P.g.rotation.z = 0; if (t > 20.9) P.walk(0, 0);
    const hv = V3(O-3,.9,0), bd = X.p1.cells, want = t < 1.6 ? hv : t < 3.2 ? hv : t < 16.4 ? V3(O+.2,1,0) : t < 20 ? bd[t < 18.6 ? 3 : 4].at : V3(O+30,1.5,4.6); if (t > 1.5 && t < 16.4 || t > 17.7) P.g.rotation.y = X.trn(P, yaw(P.g.position, want), 9); X.gz(P, t < 3 ? hv : t < 7 ? low(a,.2) : t < 16.4 ? V3(O+.4,1.6+.4*Math.sin(t*.7),0) : t < 20 ? want : V3(O+30,1.6,4.6), 8);
    const q = P.parts, give = seg(t,1.5,1.9)*(1-seg(t,2.55,2.9)), reach = Math.max(...GOT.map(T => seg(t,T-.35,T)*(1-seg(t,T+.12,T+.45)))), eat = Math.max(...EAT.map((T, i) => seg(t,T-.2,T)*(1-seg(t,BL[i]+.02,BL[i]+.22)))); q.right_arm.rotation.x = lerp(lerp(lerp(q.right_arm.rotation.x, -1.2, give), -2.3, reach), -1.62 + Math.sin(t*26)*.07, eat); q.right_arm.rotation.z = lerp(q.right_arm.rotation.z, -.12, eat); q.right_arm.rotation.y = lerp(0, -.5, eat);
    X.hh.visible = t < 2.5; X.cf.visible = t > GOT[0] && t < BL[1]; window.TR.gleam(X.cf, .35);
    if (eat > .8) X.pour('ef', 9, () => X.bits('stabilised_chorus_plant', P.g.position.clone().add(V3(.32,1.4,.05)), 1, {sp:.8, up:.4}));
    X.a = low(a,.2); X.b = low(b,.2); X.pc = P.g.position.clone().add(V3(0,1.25,0)); X.nh = a.ready ? a.wpos('head') : X.a; },
  shots:[
    [0, {on:X => X.pc.clone().lerp(V3(X.HX-3,.7,0),.55), at:(X,t,u) => V3(X.HX+.3-u*.4,1.35,3.5-u*.3), fov:50, dof:.4, follow:5}],
    [3.2, {on:X => X.nh.clone().add(V3(-.05,.06,0)), at:(X,t,u) => V3(X.HX-.55-u*.1,.5,2.75-u*.3), fov:44, dof:.9, follow:6}],
    [6.2, {on:X => V3(X.HX+.15,1.2,.2), at:(X,t,u) => V3(X.HX-1.7+u*.7,1.15,4.5-u*.3), fov:50, dof:.4}],
    [11.2, {on:X => V3(X.HX+3.6,1.9,-2.9), at:(X,t,u) => V3(X.HX+1.9+u*.5,1.5,1.3-u*.2), fov:54, dof:.4}],
    [14.2, {on:X => V3(X.HX+.75,2.05,-.2), at:(X,t,u) => V3(X.HX-1.6+u*.3,1.7,3.3-u*.2), fov:50, dof:.3}],
    [16.9, {on:X => V3(X.HX+.5,1.9,.5), at:(X,t,u) => V3(X.HX+3.1-u*.2,1.7,3.3), fov:52, dof:.4}],
    [19.8, {on:X => X.pc.clone().add(V3(.5,.05,0)), at:(X,t,u) => V3(X.HX+4.4+u*2.4,1.55,6.0), fov:50, dof:.2, follow:14}]].map(([t, q]) => [t, {a:[0,0,5], ...q}]),
  caps:[[.4,'Use a Vaulter Husk on a crafted hive.'],[3.3,'One comes out to eat it,'],[6.2,'and weaves the next block ten times as fast.'],[8.9,'Weave by weave, the whole plant turns stable.'],[11.3,'Another hive’s turns unstable, like what grows near it.'],[14.3,'Once it has all turned, they charge its ripe buds.'],[17.4,'Pick those.'],[19.9,'Charged fruit takes half the time to eat,'],[21.8,'and the next one doesn’t wait.'],[25,'']],
  cues:[[2.5,X => { X.snd('chorus_crawler/ambient'); X.emit('end_rod', V3(X.HX-2.5,.8,.4), {n:8, r:.3, v:[.2,.4,.2], sp:.4, size:.1, life:.8, col:'#ffd9a0'}); }],...[3.8,4.5,5.2].map(k => [k, X => X.snd('chorus_crawler/nibble',.8)]),[7.5,X => X.snd('chorus_crawler/weave')],[14.1,X => X.snd('chorus_crawler/weave',.8,1.1)],...[6.1,6.6,7.1,13.3].map(k => [k, X => X.snd('chorus_crawler/step',.6)]),
    ...[8.3,9.0,9.7,10.3,10.9].map((T, i) => [T, X => { X.snd('chorus_crawler/gather',.6,.9+i*.07); X.emit('end_rod', X.p1.cells[i].at, {n:12, r:.5, shell:true, v:[0,.3,0], sp:.7, size:.11, life:.8, col:'#bfe6ff'}); }]),...[11.9,12.7,13.4].map((T, i) => [T, X => { X.snd('chorus_crawler/gather',.6,.8+i*.07); X.emit('end_rod', X.p2.cells[i+2].at, {n:12, r:.5, shell:true, v:[0,.3,0], sp:.7, size:.11, life:.8, col:'#ff9ada'}); }]),
    ...[[14.9,0,'p1','#a8f0ff'],[15.7,1,'p1','#a8f0ff'],[15.3,0,'p2','#ff9ada'],[16.3,1,'p2','#ff9ada']].map(([T, i, p, col]) => [T, X => { const at = X[p].cells[X[p].cells.length-2+i].at; X.snd('enhancement/charged',p === 'p1' ? .6 : .35,p === 'p1' ? 1.1+i*.1 : .9); X.emit('end_rod', at, {n:14, r:.5, shell:true, v:[0,.4,0], sp:.8, size:.12, life:.9, col}); }]),
    ...[18.3,19.0].map((T, i) => [T, X => { X.snd('grove_sprout/break',.7,1.2); X.bits('stabilised_chorus_flower', X.p1.cells[3+i].at, 6, {sp:1.6}); }]),...[20.35,20.6,20.85,21.95,22.2,22.45].map(k => [k, X => X.snd('chorus_crawler/nibble',.6,1.3)]),
    ...[21.1,22.7].map((T, i) => [T, X => { const f = [.8,4.6,8.4]; X.snd('peeled/teleport',.7,1.25); X.emit('portal', V3(X.HX+f[i],1,2.0+.35*i), {n:26, r:.5, sp:1.5, v:[0,.2,0], size:.2, life:.8}); X.emit('reverse_portal', V3(X.HX+f[i+1],1,2.35+.35*i), {n:22, r:.5, sp:1.6, v:[0,.2,0], size:.2, life:.8}); }])]
}]});

}
