// Runs a CEM resource pack (Fresh Moves, Fresh Animations: OptiFine / EMF .jem and .jpm files) on a three.js figure.
// The pack files are not in this repository: fresh-fetch.sh downloads them, shoot.js hands them over as window.FRESH.
//   F = FRESHRIG(jem, texture)      F.parts[name]: a group per vanilla part, in the game's own model space
//   F.run(env, pose)                pose[part] = {tx,ty,tz,rx,ry,rz}, the vanilla pose going in; the same object comes back as the pack leaves it
{
const TH = window.THREE, D = Math.PI/180, X6 = /^(tx|ty|tz|rx|ry|rz|sx|sy|sz|visible|visible_boxes)$/;
const wrapr = a => Math.atan2(Math.sin(a), Math.cos(a)), hash = v => { const x = Math.sin((v || 0)*127.1 + 311.7)*43758.5453; return x - Math.floor(x); };
const FN = {sin:Math.sin, cos:Math.cos, tan:Math.tan, asin:Math.asin, acos:Math.acos, atan:Math.atan, atan2:Math.atan2, abs:Math.abs, floor:Math.floor, ceil:Math.ceil, round:Math.round, sqrt:Math.sqrt, exp:Math.exp, log:Math.log, pow:Math.pow, min:Math.min, max:Math.max, signum:Math.sign,
  torad:a => a*D, todeg:a => a/D, frac:a => a - Math.floor(a), fmod:(a, b) => ((a % b) + b) % b, clamp:(a, b, c) => Math.max(b, Math.min(c, a)), lerp:(k, a, b) => a + (b - a)*k, random:hash, between:(v, a, b) => v >= a && v <= b, equals:(a, b, e) => Math.abs(a - b) <= e, in:(v, ...l) => l.includes(v), wraprad:wrapr, wrapdeg:a => wrapr(a*D)/D,
  degdiff:(a, b) => wrapr((b - a)*D)/D, raddiff:(a, b) => wrapr(b - a), print:(a, b, c) => c, printb:(a, b, c) => c, catch:(a, b) => Number.isFinite(a) ? a : b,
  easeinoutsine:(k, a, b) => a + (b - a)*(.5 - Math.cos(Math.PI*k)/2)};
// the pack's formulas, turned into one JavaScript function
function compile(src){
  const T = String(src).match(/\d*\.?\d+(?:e-?\d+)?|[A-Za-z_][\w.:]*|&&|\|\||[=!<>]=|[-+*/%()<>!,]/gi) || []; let i = 0;
  const expr = end => { let o = ''; while (i < T.length && !(end && (T[i] === ',' || T[i] === ')'))) o += atom(); return o || '0'; };
  const args = () => { const a = []; i++; if (T[i] === ')'){ i++; return a; } for (;;){ a.push(expr(true)); if (T[i++] === ')') return a; } };
  const atom = () => { const t = T[i++]; if (t === '('){ const e = expr(true); i++; return '(' + e + ')'; }
    if (/^[A-Za-z_]/.test(t)){ if (T[i] === '('){ const a = args(); if (t === 'if'){ let o = a.length % 2 ? '(' + a[a.length-1] + ')' : '0'; for (let k = a.length - (a.length % 2 ? 3 : 2); k >= 0; k -= 2) o = `((${a[k]})?(${a[k+1]}):${o})`; return o; } if (!FN[t]) console.log('fresh: no function ' + t); return `F.${t}(${a.join(',')})`; }
      if (t === 'pi') return 'Math.PI'; if (t === 'true' || t === 'false') return t; return `(+S[${JSON.stringify(t)}]||0)`; }
    return t === '==' ? '===' : t === '!=' ? '!==' : ' ' + t + ' '; };
  return expr(false);
}
const VN = [[0,0,-1],[0,0,1],[-1,0,0],[1,0,0],[0,-1,0],[0,1,0]];
function box(b, o, tw, th, mir){ const [x, y, z, w, h, d] = b.coordinates, s = b.sizeAdd || 0, x0 = -(x+w) - o[0] - s, x1 = -x - o[0] + s, y0 = -(y+h) - o[1] - s, y1 = -y - o[1] + s, z0 = z + o[2] - s, z1 = z + d + o[2] + s;
  const V = [[x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]], F = [[1,0,3,2],[4,5,6,7],[0,4,7,3],[5,1,2,6],[5,4,0,1],[2,3,7,6]]; let U;
  if (b.textureOffset){ const [u, v] = b.textureOffset; U = [[u+d,v+d,u+d+w,v+d+h],[u+d+w+d,v+d,u+2*d+2*w,v+d+h],[u,v+d,u+d,v+d+h],[u+d+w,v+d,u+2*d+w,v+d+h],[u+d,v,u+d+w,v+d],[u+d+w,v+d,u+d+2*w,v]]; }
  else { const flat = q => q && [Math.min(q[0],q[2]), Math.min(q[1],q[3]), Math.max(q[0],q[2]), Math.max(q[1],q[3])]; U = [b.uvNorth, b.uvSouth, b.uvEast, b.uvWest, flat(b.uvUp), flat(b.uvDown)]; }
  const p = [], n = [], t = []; F.forEach((f, k) => { let q = U[k]; if (!q) return; if (mir && k < 4) q = [q[2], q[1], q[0], q[3]]; const c = [[q[2],q[1]],[q[0],q[1]],[q[0],q[3]],[q[2],q[3]]]; for (const j of [0,1,2,0,2,3]){ p.push(...V[f[j]]); n.push(...VN[k]); t.push(c[j][0]/tw, 1 - c[j][1]/th); } });
  const g = new TH.BufferGeometry(); g.setAttribute('position', new TH.Float32BufferAttribute(p, 3)); g.setAttribute('normal', new TH.Float32BufferAttribute(n, 3)); g.setAttribute('uv', new TH.Float32BufferAttribute(t, 2)); return g; }
window.FRESHRIG = (jem, mat, q={}) => { const [tw, th] = jem.textureSize || [64, 64], parts = {}, node = {}, top = {}, code = [], init = {};
  const anims = m => { for (const a of m.animations || []) for (const k in a) code.push(`S[${JSON.stringify(k)}]=${compile(a[k])};`); };
  // sub-models: y up in the file, y down in the game
  const sub = (m, at, off) => { const g = new TH.Group(), t = m.translate || [0,0,0], r = m.rotate || [0,0,0], P = {tx:-t[0], ty:-t[1], tz:t[2], rx:-r[0]*D, ry:-r[1]*D, rz:r[2]*D, sx:m.scale || 1, sy:m.scale || 1, sz:m.scale || 1}; at.add(g); g.rotation.order = 'ZYX'; g.off = off; if (m.id){ node[m.id] = g; for (const k in P) init[m.id + '.' + k] = P[k]; } g.rest = P; put(g, P);
    for (const b of m.boxes || []) g.add(new TH.Mesh(box(b, [0,0,0], tw, th, m.mirrorTexture === 'u'), mat)); for (const s of m.submodels || []) sub(s, g, null); anims(m); };
  const put = (g, P) => { const o = g.off || [0,0,0]; g.position.set(P.tx - o[0], P.ty - o[1], P.tz - o[2]); g.rotation.set(P.rx, P.ry, P.rz); g.scale.set(P.sx || 1e-4, P.sy || 1e-4, P.sz || 1e-4); };
  for (const m of jem.models){ if (!m.part) continue; if (q.skip && q.skip.includes(m.part)) { anims(m); continue; } const t = m.translate || [0,0,0], g = parts[m.part] = new TH.Group(); g.rotation.x = Math.PI; g.scale.setScalar(1/16); g.pivot = [t[0], t[1]+24, -t[2]];
    // boxes and first-level sub-models sit in whole-model space; the part turns about its pivot
    for (const b of m.boxes || []) g.add(new TH.Mesh(box(b, [t[0], t[1], t[2]], tw, th), mat)); for (const s of m.submodels || []) sub(s, g, [t[0], t[1], -t[2]]); anims(m); }
  let f; try { f = new Function('S', 'F', code.join('\n')); } catch (e){ console.log('fresh: ' + e.message); f = () => {}; }
  const S = {}; return {parts, node, S, run(env, pose){ Object.assign(S, init, env); for (const p in pose) for (const k in pose[p]) S[p + '.' + k] = pose[p][k]; f(S, FN); for (const p in pose) for (const k in pose[p]) pose[p][k] = S[p + '.' + k];
    for (const n in node){ const P = {}; for (const k of ['tx','ty','tz','rx','ry','rz','sx','sy','sz']) P[k] = S[n + '.' + k]; put(node[n], P); if (n + '.visible' in S) node[n].visible = !!S[n + '.visible']; } return pose; }}; };
}
