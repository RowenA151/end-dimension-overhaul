// Fresh Moves on the trailers' players, live in the book, and Fresh Animations on their vanilla mobs, in films only.
//   Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0), https://modrinth.com/resourcepack/tras-fresh-player: its player is in
//   packs/fresh-moves/player.js, which sets window.FRESH.
//   Fresh Animations by FreshLX (videos allowed with credit, no redistribution), https://modrinth.com/resourcepack/fresh-animations:
//   its files never go into this repository, the book or anything published. scripts/book-film-trailer.js hands them over from the
//   unpacked pack as window.FRESH.
//
//   await FRESHRIG.load()          decodes the packs' textures; call it before a trailer is mounted
//   F = FRESHRIG(jem, mat, q)      F.parts[name]: a group per vanilla part, in the game's own model space
//   F.run(env, pose)               pose[part] = {tx,ty,tz,rx,ry,rz}: the vanilla pose going in; the same object comes back as the pack leaves it
//   FRESHRIG.player(P, X)          puts the pack on a trailer's player (X.player)       } each adds {back(), draw(t, dt, back)}
//   FRESHRIG.mob(A, id, q, X)      puts the pack on a vanilla mob a trailer casts       } to X.fresh, which trailers.js calls
{
const TH = window.THREE, D = Math.PI/180, V3 = (x=0, y=0, z=0) => new TH.Vector3(x, y, z), cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x)), lerp = (a, b, u) => a + (b - a)*u;
const wrapr = a => Math.atan2(Math.sin(a), Math.cos(a)), hash = v => { const x = Math.sin((v || 0)*127.1 + 311.7)*43758.5453; return x - Math.floor(x); };
const FN = {sin:Math.sin, cos:Math.cos, tan:Math.tan, asin:Math.asin, acos:Math.acos, atan:Math.atan, atan2:Math.atan2, abs:Math.abs, floor:Math.floor, ceil:Math.ceil, round:Math.round, sqrt:Math.sqrt, exp:Math.exp, log:Math.log, pow:Math.pow, min:Math.min, max:Math.max, signum:Math.sign,
  torad:a => a*D, todeg:a => a/D, frac:a => a - Math.floor(a), fmod:(a, b) => ((a % b) + b) % b, clamp:(a, b, c) => Math.max(b, Math.min(c, a)), lerp:(k, a, b) => a + (b - a)*k, random:hash, between:(v, a, b) => v >= a && v <= b, equals:(a, b, e) => Math.abs(a - b) <= e, in:(v, ...l) => l.includes(v), wraprad:wrapr, wrapdeg:a => wrapr(a*D)/D,
  degdiff:(a, b) => wrapr((b - a)*D)/D, raddiff:(a, b) => wrapr(b - a), print:(a, b, c) => c, printb:(a, b, c) => c, catch:(a, b) => Number.isFinite(a) ? a : b,
  easeinoutsine:(k, a, b) => a + (b - a)*(.5 - Math.cos(Math.PI*k)/2)};
// ---------- a pack's formulas, turned into one JavaScript function ----------
function compile(src){
  const T = String(src).match(/\d*\.?\d+(?:e-?\d+)?|[A-Za-z_][\w.:]*|&&|\|\||[=!<>]=|[-+*/%()<>!,]/gi) || []; let i = 0;
  const expr = end => { let o = ''; while (i < T.length && !(end && (T[i] === ',' || T[i] === ')'))) o += atom(); return o || '0'; };
  const args = () => { const a = []; i++; if (T[i] === ')'){ i++; return a; } for (;;){ a.push(expr(true)); if (T[i++] === ')') return a; } };
  const atom = () => { const t = T[i++]; if (t === '('){ const e = expr(true); i++; return '(' + e + ')'; }
    if (/^[A-Za-z_]/.test(t)){ if (T[i] === '('){ const a = args(); if (t === 'if'){ let o = a.length % 2 ? '(' + a[a.length-1] + ')' : '0'; for (let k = a.length - (a.length % 2 ? 3 : 2); k >= 0; k -= 2) o = `((${a[k]})?(${a[k+1]}):${o})`; return o; } if (!FN[t]) console.error('fresh: no function ' + t); return `F.${t}(${a.join(',')})`; }
      if (t === 'pi') return 'Math.PI'; if (t === 'true' || t === 'false') return t; return `(+S[${JSON.stringify(t)}]||0)`; }
    return t === '==' ? '===' : t === '!=' ? '!==' : ' ' + t + ' '; };
  return expr(false);
}
// ---------- a pack's boxes; faces whose part of the skin is empty are left out (a player has some 500, most of them for other skins' eyes) ----------
const VN = [[0,0,-1],[0,0,1],[-1,0,0],[1,0,0],[0,-1,0],[0,1,0]];
function seen(px, q, tw, th){ if (!px) return true; const kx = px.width/tw, ky = px.height/th, x0 = Math.max(0, Math.floor(Math.min(q[0], q[2])*kx + .01)), x1 = Math.min(px.width, Math.ceil(Math.max(q[0], q[2])*kx - .01)), y0 = Math.max(0, Math.floor(Math.min(q[1], q[3])*ky + .01)), y1 = Math.min(px.height, Math.ceil(Math.max(q[1], q[3])*ky - .01));
  for (let y=y0;y<y1;y++) for (let x=x0;x<x1;x++) if (px.data[(y*px.width + x)*4 + 3] >= 128) return true; return false; }
function box(b, o, tw, th, mir, px){ const [x, y, z, w, h, d] = b.coordinates, s = b.sizeAdd || 0, x0 = -(x+w) - o[0] - s, x1 = -x - o[0] + s, y0 = -(y+h) - o[1] - s, y1 = -y - o[1] + s, z0 = z + o[2] - s, z1 = z + d + o[2] + s;
  const V = [[x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]], F = [[1,0,3,2],[4,5,6,7],[0,4,7,3],[5,1,2,6],[5,4,0,1],[2,3,7,6]]; let U;
  if (b.textureOffset){ const [u, v] = b.textureOffset; U = [[u+d,v+d,u+d+w,v+d+h],[u+d+w+d,v+d,u+2*d+2*w,v+d+h],[u,v+d,u+d,v+d+h],[u+d+w,v+d,u+2*d+w,v+d+h],[u+d,v,u+d+w,v+d],[u+d+w,v+d,u+d+2*w,v]]; if (mir) U = [U[0], U[1], U[3], U[2], [U[4][2],U[4][1],U[4][0],U[4][3]], [U[5][2],U[5][1],U[5][0],U[5][3]]]; }
  else { const flat = q => q && [Math.min(q[0],q[2]), Math.min(q[1],q[3]), Math.max(q[0],q[2]), Math.max(q[1],q[3])]; U = [b.uvNorth, b.uvSouth, b.uvEast, b.uvWest, flat(b.uvUp), flat(b.uvDown)]; }
  const p = [], n = [], t = []; F.forEach((f, k) => { let q = U[k]; if (!q || !seen(px, q, tw, th)) return; if (mir && k < 4) q = [q[2], q[1], q[0], q[3]]; const c = [[q[2],q[1]],[q[0],q[1]],[q[0],q[3]],[q[2],q[3]]]; for (const j of [0,1,2,0,2,3]){ p.push(...V[f[j]]); n.push(...VN[k]); t.push(c[j][0]/tw, 1 - c[j][1]/th); } });
  if (!p.length) return null; const g = new TH.BufferGeometry(); g.setAttribute('position', new TH.Float32BufferAttribute(p, 3)); g.setAttribute('normal', new TH.Float32BufferAttribute(n, 3)); g.setAttribute('uv', new TH.Float32BufferAttribute(t, 2)); return g; }
// all of a group's boxes in one mesh
function boxes(list, mat){ list = list.filter(Boolean); if (!list.length) return null; if (list.length === 1) return new TH.Mesh(list[0], mat); const g = new TH.BufferGeometry(); for (const [k, n] of [['position',3],['normal',3],['uv',2]]) g.setAttribute(k, new TH.Float32BufferAttribute([].concat(...list.map(q => Array.from(q.attributes[k].array))), n)); return new TH.Mesh(g, mat); }

// q.skip: parts not wanted; q.px: the skin's pixels; q.lib: .jpm files by name (Fresh Animations keeps its formulas there)
const RIG = window.FRESHRIG = (jem, mat, q={}) => { const [tw, th] = jem.textureSize || [64, 64], parts = {}, node = {}, code = [], init = {};
  const anims = m => { const src = m.model && q.lib && q.lib[m.model] ? (q.lib[m.model].animations || []) : []; for (const a of src.concat(m.animations || [])) for (const k in a) code.push(`S[${JSON.stringify(k)}]=${compile(a[k])};`); };
  const put = (g, P) => { const o = g.off || [0,0,0]; g.position.set(P.tx - o[0], P.ty - o[1], P.tz - o[2]); g.rotation.set(P.rx, P.ry, P.rz); g.scale.set(P.sx || 1e-4, P.sy || 1e-4, P.sz || 1e-4); };
  const fill = (g, m, o, mir) => { const h = boxes((m.boxes || []).map(b => box(b, o, tw, th, mir, q.px)), mat); if (h) g.add(h); };
  // sub-models: y up in the file, y down in the game
  const sub = (m, at, off) => { const g = new TH.Group(), t = m.translate || [0,0,0], r = m.rotate || [0,0,0], P = {tx:-t[0], ty:-t[1], tz:t[2], rx:-r[0]*D, ry:-r[1]*D, rz:r[2]*D, sx:m.scale || 1, sy:m.scale || 1, sz:m.scale || 1}; at.add(g); g.rotation.order = 'ZYX'; g.off = off; if (m.id){ node[m.id] = g; for (const k in P) init[m.id + '.' + k] = P[k]; } put(g, P);
    fill(g, m, [0,0,0], m.mirrorTexture === 'u'); for (const s of m.submodels || []) sub(s, g, null); anims(m); };
  for (const m of jem.models){ if (!m.part) continue; if (q.skip && q.skip.includes(m.part)){ anims(m); continue; } const t = m.translate || [0,0,0], g = parts[m.part] = new TH.Group(); g.rotation.x = Math.PI; g.scale.setScalar(1/16); g.pivot = [t[0], t[1]+24, -t[2]];
    // boxes and first-level sub-models sit in whole-model space; the part turns about its pivot
    fill(g, m, t, m.mirrorTexture === 'u'); for (const s of m.submodels || []) sub(s, g, [t[0], t[1], -t[2]]); anims(m); }
  let f; try { f = new Function('S', 'F', code.join('\n')); } catch (e){ console.error('fresh: ' + e.message); f = () => {}; }
  // groups with nothing to draw still take their turn in the maths, but needn't be walked by the renderer
  const S = {}; return {parts, node, S, run(env, pose){ Object.assign(S, init, env); for (const p in pose) for (const k in pose[p]) S[p + '.' + k] = pose[p][k]; f(S, FN); for (const p in pose) for (const k in pose[p]) pose[p][k] = S[p + '.' + k];
    for (const n in node){ const P = {}; for (const k of ['tx','ty','tz','rx','ry','rz','sx','sy','sz']) P[k] = S[n + '.' + k]; put(node[n], P); if (n + '.visible' in S) node[n].visible = !!S[n + '.visible']; } return pose; }}; };

// ---------- the packs' textures ----------
const TEX = {}; let ready;
const picture = src => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = () => no(new Error('fresh: no picture ' + src.slice(0, 60))); i.src = src; });
const canvas = (im, f) => { const c = document.createElement('canvas'); c.width = im.width; c.height = im.height; const x = c.getContext('2d'); if (f) f(x); x.drawImage(im, 0, 0); return c; };
const keep = (n, c) => { const t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; TEX[n] = {t, px:c.getContext('2d').getImageData(0, 0, c.width, c.height)}; };
RIG.load = () => ready = ready || (async () => { const T = window.FRESH.tex, im = {}; for (const n in T) keep(n, canvas(im[n] = await picture(T[n]), n === 'enderman_eyes' ? x => { x.fillStyle = '#000'; x.fillRect(0, 0, 999, 999); } : null));
  // the mod's cracks, laid over the pack's shulker
  if (im.shulker) try { const [a, b] = await Promise.all(['shulker', 'shulker-cracked'].map(n => picture(`creatures/${n}.png`))), c = canvas(im.shulker), x = c.getContext('2d'), A = canvas(a).getContext('2d').getImageData(0,0,64,64).data, B = canvas(b).getContext('2d').getImageData(0,0,64,64).data, o = x.getImageData(0,0,64,64); for (let i=0;i<A.length;i+=4) if (A[i] !== B[i] || A[i+1] !== B[i+1] || A[i+2] !== B[i+2] || A[i+3] !== B[i+3]) for (let k=0;k<4;k++) o.data[i+k] = B[i+k]; x.putImageData(o, 0, 0); keep('shulker@cracked', c); } catch (e){ console.error(e.message); } })();

// ---------- how a body moves over the ground: distance covered and speed, smoothed; a cut to another place isn't movement ----------
const UP = V3(), WP = V3(), Q0 = new TH.Quaternion(), E0 = new TH.Euler();
const mover = () => ({p:V3(), v:0, yaw:0, step(g, dt, back){ g.updateWorldMatrix(true, false); WP.setFromMatrixPosition(g.matrixWorld); const dx = WP.x - this.p.x, dz = WP.z - this.p.z, d = Math.hypot(dx, dz), first = !this.on; this.on = true; this.p.copy(WP);
  UP.set(0,0,1).transformDirection(g.matrixWorld); this.dir = dx*UP.x + dz*UP.z < -.35*d ? -1 : 1; UP.set(0,1,0).transformDirection(g.matrixWorld); this.up = UP.y;
  if (back || first || dt <= 0){ if (back) this.v = 0; return 0; } const sp = d/dt; if (sp > 16) return 0; this.v += (sp - this.v)*(1 - Math.exp(-dt*11)); return d; }});
const conv = (r, o) => { E0.setFromQuaternion(Q0.setFromEuler(r), 'ZYX'); o.rx = E0.x; o.ry = -E0.y; o.rz = -E0.z; return o; };
let count = 0;

// ---------- players ----------
// The trailer goes on writing the vanilla pose to P.parts. After its turn the pose is read, handed to the pack and the
// pack's answer drawn; before its next turn its own numbers are put back, so nothing of the pack leaks into them.
const VAN = ['head','body','right_arm','left_arm','right_leg','left_leg'], TWIN = {headwear:'hat', jacket:'body', right_sleeve:'right_arm', left_sleeve:'left_arm', right_pants:'right_leg', left_pants:'left_leg'};
RIG.player = (P, X) => {
  const pt = P.parts, g = P.g, skin = g.userData.skin || 'player', name = 'wide/' + (skin === 'player' ? 'steve' : skin.replace('player-', '')), K = TEX[name], jem = window.FRESH.player; if (!K || !jem) return;
  const mat = pt.body.material; mat.map = K.t; mat.needsUpdate = true; const F = RIG(jem, mat, {skip:['cloak'], px:K.px}), HOME = {}, id = 3 + 7*count++;
  for (const n in pt){ HOME[n] = pt[n].position.clone(); pt[n].children.slice().forEach(c => pt[n].remove(c)); pt[n].geometry = new TH.BufferGeometry(); pt[n].visible = true; }
  for (const n in F.parts) if (pt[TWIN[n] || n]) pt[TWIN[n] || n].add(F.parts[n]); for (const n of VAN) F.parts[n].children.forEach(m => { if (m.isMesh) m.castShadow = true; });
  const mv = mover(), st = P.rig = {F, ls:0, L:0, D:0, run:0, hurt:0, sw:0, seat:0}; let own = null;
  // P.walk gives the arms the game's own swing, in step with the pack's legs; the legs are left to the pack
  g.userData.walk = () => { const c = Math.cos(st.ls*.6662 + Math.PI)*st.Lf*(P.sneaking ? .7 : 1); pt.right_arm.rotation.set(c, 0, 0); pt.left_arm.rotation.set(-c, 0, 0); pt.right_leg.rotation.set(0,0,0); pt.left_leg.rotation.set(0,0,0); pt.body.rotation.y = 0; };
  st.Lf = 0; P.walk = () => { g.userData.walk(); const b = .05 + Math.cos(X.t*1.8)*.05, z = Math.sin(X.t*1.34)*.05; P.carry(); pt.right_arm.rotation.z = b; pt.left_arm.rotation.z = -b; pt.right_arm.rotation.x += z; pt.left_arm.rotation.x -= z; };
  { const hu = P.hurt; P.hurt = k => { if (k > .5 && !st.sore) st.hurt = 10; st.sore = k > .5; hu(k); }; const sw = P.swing; P.swing = (t, t0, k) => { const u = (t - t0)/.34; if (u > 0 && u < 1) st.sw = u; sw(t, t0, k); }; }
  const elytra = () => P.glide ?? (P.glide = g.children.some(c => c.userData.mob === 'elytra'));
  X.fresh.push({
    back(){ if (own) for (const n in pt){ pt[n].position.copy(own[n][0]); pt[n].rotation.copy(own[n][1]); } own = null; },
    draw(t, dt, back){
      const d = mv.step(g, dt, back), w = g.visible; own = {}; for (const n in pt) own[n] = [pt[n].position.clone(), pt[n].rotation.clone()];
      const L0 = pt.left_leg.rotation, R0 = pt.right_leg.rotation, dt1 = back ? 1 : dt, ease = r => 1 - Math.exp(-dt1*r);
      // legs the trailer poses itself (a leap, a fall, a step to the side) stay its own, and the pack's stride gives way to them
      const legs = Math.max(...[L0, R0].flatMap(r => [Math.abs(r.x), Math.abs(r.y), Math.abs(r.z)])), glide = elytra(), want = cl((legs - .06)/.22); st.D += (want - st.D)*ease(want > st.D ? 30 : 9);
      const seat = P.riding ? 1 : cl((Math.min(-L0.x, -R0.x) - 1)/.2)*cl(1.6 - Math.abs(L0.x - R0.x)*4)*(mv.up > .6 ? 1 : 0); st.seat = seat;
      const fy = X.floor(mv.p.x, mv.p.z), air = fy > -90 && mv.p.y - fy > .3 || fy <= -90, up = cl((mv.up - .55)/.3);
      // stride: long enough for the ground covered, so feet don't slide at a stroll either
      const v = mv.v, L1 = v < .12 ? 0 : Math.min(1, Math.pow(v/4.4, .62)), foot = lerp(.75, 1.2, st.run)*6*Math.min(1, 2*st.L)/16 + .75*Math.sin(lerp(45, 55, st.run)*D*st.L);
      st.L += (L1 - st.L)*ease(12); st.run += ((v > 5 && !air && up > .5 ? 1 : 0) - st.run)*ease(9); if (st.run < .02) st.run = 0; if (st.run > .98) st.run = 1;
      if (d) st.ls += mv.dir*Math.min(d*9.43/(4*Math.max(foot, .16))*1.08, dt*22); const lspd = st.L*(1 - st.D)*(1 - seat)*up*(glide ? 0 : 1)*(air ? .55 : 1); st.Lf = st.L*up*(1 - seat);
      st.hurt = Math.max(0, st.hurt - dt*20);
      // the trailer's crouch: the body leant about .5 and lowered. How far lowered says how far down he is
      const body = pt.body, sn = P.sneak !== undefined ? +P.sneak : body.rotation.x > .02 ? cl((HOME.body.y - body.position.y)/.2, 0, 1.1) : 0, k = sn < .02 ? 0 : sn; P.sneaking = k > .5;
      if (!w) return;
      // a body turns after its head: past some 30 degrees the rest comes from the shoulders and the feet, as in the game
      const hy = pt.head.rotation.y, turn = seat > .5 || glide ? 0 : Math.sign(hy)*Math.max(0, Math.abs(hy) - .5)*up*(1 - Math.min(1, lspd*1.4)); if (turn){ pt.head.rotation.y -= turn; pt.hat.rotation.y = pt.head.rotation.y; }
      const drop = {body:[-.2,0], head:[-.26,0], hat:[-.26,0], right_arm:[-.2,0], left_arm:[-.2,0], right_leg:[0,-.25], left_leg:[0,-.25]};
      const pose = () => { const o = {}; for (const n of VAN.concat(Object.keys(TWIN))){ const m = TWIN[n] || n, h = HOME[m], q = o[n] = {tx:h.x*16, ty:24 - h.y*16, tz:-h.z*16, rx:0, ry:0, rz:0}; if (!/leg|pants/.test(n)) conv(pt[m].rotation, q); } return o; };
      const base = pose(), yaw = base.head.ry/D, pitch = base.head.rx/D;
      const run = (sp, sneak) => F.run({limb_swing:st.ls, limb_speed:lspd, age:t*20 + 900 + id*37, time:t*20, frame_time:dt, id, head_yaw:yaw, head_pitch:pitch, hurt_time:st.hurt, is_hurt:st.hurt > 0, is_on_ground:!air || seat > .5, is_alive:true, is_sprinting:sp, is_sneaking:sneak, is_riding:seat > .5, is_gliding:glide, is_swinging:st.sw > 0, swing_progress:st.sw, move_forward:lspd > .05 ? mv.dir : 0, move_strafing:0}, pose());
      const mix = (a, b, u) => { const o = {}; for (const n of VAN){ o[n] = {}; for (const c in a[n]) o[n][c] = lerp(a[n][c], b[n][c], u); } return o; };
      let A = st.run === 1 ? null : run(false, false); if (st.run > 0){ const B = run(true, false); A = A ? mix(A, B, st.run) : B; } if (k > 0) A = mix(A, run(false, true), Math.min(1, k)); st.sw = 0;
      for (const n of VAN){ const p = pt[n], q = A[n], H = HOME[n], o = own[n], e = drop[n], leg = /leg/.test(n);
        p.position.set(q.tx/16, 1.5 - q.ty/16 - .125*Math.min(1, k), -q.tz/16); // (the game draws a sneaking player two pixels lower)
        p.rotation.set(q.rx, -q.ry, -q.rz, 'ZYX');
        // where the trailer moved a part itself, other than by crouching, it moves the pack's
        const r = [o[0].x - H.x, o[0].y - H.y - e[0]*k, o[0].z - H.z - e[1]*k]; if (k < .02 && Math.hypot(...r) > .01) p.position.add(V3(...r));
        if (leg){ conv(o[1], E0L); if (seat > .5) p.rotation.set(E0L.rx, -E0L.ry, -E0L.rz, 'ZYX'); else { p.rotation.x += E0L.rx; p.rotation.y -= E0L.ry; p.rotation.z -= E0L.rz; } }
        if (n === 'body'){ const lean = o[1].x*(1 - Math.min(1, k)); p.rotation.x += lean; p.rotation.z += o[1].z; } }
      if (turn) for (const n of VAN){ pt[n].position.applyAxisAngle(YY, turn); pt[n].quaternion.premultiply(Q0.setFromAxisAngle(YY, turn)); }
      pt.hat.position.copy(pt.head.position); pt.hat.rotation.copy(pt.head.rotation);
    }});
};
const E0L = {}, YY = V3(0,1,0);

// ---------- vanilla mobs ----------
// The trailer's clips still run on the hidden vanilla model. What the trailer (or the stage's own glances) adds on top of a
// clip is measured there each frame and carried over: turns of the head as the game's head yaw and pitch, the rest as it is.
// Mobs of the mod's own that borrow a vanilla model (the Aberrant Enderman) are not the packs' business and keep their clips.
const MOB = {
  enderman:{jem:'enderman', tex:'enderman', glow:'enderman_eyes', stride:2.5, map:{head:'headwear', body:'body', right_arm:'right_arm', left_arm:'left_arm', right_leg:'right_leg', left_leg:'left_leg'}, pose:{head:[0,-13,0], headwear:[0,-13,0], body:[0,-14,0], right_arm:[-5,-12,0], left_arm:[5,-12,0], right_leg:[-2,-5,0], left_leg:[2,-5,0]}},
  cat:{jem:'cat', tex:'cat', stride:3.2, map:{body:'body'}, env:{is_tamed:true, health:10}, pose:{head:[0,15,-9], body:[0,12,-10], tail:[0,15,8], tail2:[0,20,14], front_left_leg:[1.2,14.1,-5], front_right_leg:[-1.2,14.1,-5], back_left_leg:[1.1,18,5], back_right_leg:[-1.1,18,5]}},
  shulker:{jem:'shulker', tex:'shulker', stride:0, map:{base:'base'}, pose:{base:[0,24,0], lid:[0,24,0], head:[0,12,0]}},
};
RIG.mob = (A, mid, q, X) => {
  const [base, vr] = mid.split('@'), C = MOB[base], jem = C && window.FRESH.mobs && window.FRESH.mobs[C.jem], K = C && (vr ? TEX[base + '@' + vr] : TEX[C.tex]); if (!jem || !K || !A.M) return;
  const mat = new TH.MeshLambertMaterial({map:K.t, alphaTest:.5, side:TH.DoubleSide}); if (C.glow && TEX[C.glow]){ mat.emissive = new TH.Color('#ffffff'); mat.emissiveMap = TEX[C.glow].t; } mat.userData.t0 = false;
  const F = RIG(jem, mat, {px:K.px, lib:window.FRESH.jpm}), H = new TH.Group(), W = {}, id = 5 + 11*count++, mv = mover(); H.rotation.y = base === 'shulker' ? 0 : Math.PI; /* the game draws a shulker's body turned about, and turns its head back */ H.scale.setScalar(q.s || 1);
  for (const n in F.parts){ W[n] = new TH.Group(); W[n].rotation.order = 'ZYX'; W[n].add(F.parts[n]); H.add(W[n]); }
  // the shulker's lid and head hang from its base in the pack; here each has to be able to leave on its own
  if (base === 'shulker') for (const n of ['lid2', 'head2']){ const w = W[n] = new TH.Group(), s = new TH.Group(); s.rotation.x = Math.PI; s.scale.setScalar(1/16); s.add(F.node[n]); w.add(s); H.add(w); }
  H.traverse(m => { if (m.isMesh){ const s = m.geometry.attributes.position.array.length; m.castShadow = s > 36; m.receiveShadow = true; } });
  const old = A.inner.children[0]; old.visible = false; A.inner.add(H); A.mats = A.mats.concat(mat); A.rig = F;
  // what the clip alone did to each bone
  const snap = {}, B = A.M.bones, take = () => { for (const n in B) snap[n] = [B[n].position.clone(), B[n].rotation.x, B[n].rotation.y, B[n].rotation.z]; }; { const ps = A.pose; A.pose = (...a) => { ps(...a); take(); }; } take();
  { const hu = A.hurt; A.hurt = k => { if (k > .5 && !A.sore) st.hurt = 10; hu(k); }; } const st = {ls:id, L:0, hurt:0, n:0}, Z = {rx:0, ry:0, rz:0, tx:0, ty:0, tz:0};
  const f = base === 'shulker' ? -1 : 1, added = n => { const b = B[n], s = snap[n]; return b ? {rx:-f*(b.rotation.x - s[1]), ry:-(b.rotation.y - s[2]), rz:f*(b.rotation.z - s[3]), tx:-f*(b.position.x - s[0].x), ty:-(b.position.y - s[0].y), tz:f*(b.position.z - s[0].z)} : Z; };
  X.fresh.push({back(){}, draw(t, dt, back){
    const d = mv.step(A.g, dt, back); st.L += (Math.min(1, mv.v*4/20) - st.L)*(1 - Math.exp(-dt*9)); if (mv.v < .1) st.L *= Math.exp(-dt*12); st.ls += d*C.stride*mv.dir/(A.g.scale.y*(q.s || 1)); st.hurt = Math.max(0, st.hurt - dt*20); st.n++; if (!A.g.visible) return;
    const h = added('head'), pose = {}, cam = X.fill.position; for (const p in C.pose){ const [x, y, z] = C.pose[p]; pose[p] = {tx:x, ty:y, tz:z, rx:0, ry:0, rz:0}; }
    let out = false; if (base === 'shulker'){ const l = added('lid'); pose.lid.ty += Math.min(0, l.ty); pose.lid.ry = l.ry; pose.head.ry = Math.PI + h.ry; out = Math.abs(l.tx) + Math.abs(l.tz) > .3 || Math.abs(l.rz) > .1; if (out){ pose.lid.ty = 24; pose.lid.ry = 0; } st.l = l; }
    F.run({limb_swing:st.ls, limb_speed:st.L, age:t*20 + 400 + id*53, time:t*20, frame_time:dt, frame_counter:st.n, id, head_yaw:h.ry/D, head_pitch:h.rx/D, hurt_time:st.hurt, is_hurt:st.hurt > 0, is_on_ground:true, is_alive:true, health:20, is_aggressive:!!A.angry, is_sitting:!!A.sit, is_sprinting:!!A.sprint, pos_x:mv.p.x, pos_y:mv.p.y, pos_z:mv.p.z, player_pos_x:cam.x, player_pos_y:cam.y, player_pos_z:cam.z, ...C.env}, pose);
    for (const n in pose) if (W[n]){ const p = pose[n]; W[n].position.set(p.tx/16, 1.5 - p.ty/16, -p.tz/16); W[n].rotation.set(p.rx, -p.ry, -p.rz); }
    for (const b in C.map){ const a = b === 'head' ? {...Z, rz:h.rz} : added(b), w = W[C.map[b]]; w.rotation.x += a.rx; w.rotation.y -= a.ry; w.rotation.z -= a.rz; w.position.x += a.tx/16; w.position.y -= a.ty/16; w.position.z -= a.tz/16; }
    if (base === 'shulker'){ W.lid2.position.y = W.head2.position.y = 1.5 - 24/16; const l = st.l, n = F.node.lid2; W.head2.visible = B.head.visible !== false; W.lid2.visible = B.lid.visible !== false;
      if (out){ W.lid2.position.set(l.tx/16, -l.ty/16, -l.tz/16); W.lid2.rotation.set(l.rx, -l.ry, -l.rz); n.position.set(0, -2, 0); n.rotation.set(0, 0, 0); } else W.lid2.rotation.set(0,0,0), W.lid2.position.set(0,0,0); }
  }});
};
}
