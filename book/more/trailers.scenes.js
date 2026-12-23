// What the book's own films share (trailers.scenes-<part>.js): people who walk a place, blocks that change, things that
// open and fill. The films stand in real pieces of the world (places.js) and run on the creatures' stage (trailers.js).
{
const T = window.TR, {TH, V3, cl, lerp, ss, seg, blk, hn} = T;
// glide(K, t): along [[t, x, y, z], ...] at a steady pace, at rest where two keys share a place or jump (a cut)
const glide = (K, t) => { const n = K.length; if (t <= K[0][0]) return V3(K[0][1], K[0][2], K[0][3]); if (t >= K[n-1][0]) return V3(K[n-1][1], K[n-1][2], K[n-1][3]);
  let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], p = K[i-1] || a, q = K[i+2] || b, h = b[0] - a[0], u = (t - a[0])/h, u2 = u*u, u3 = u2*u, o = [0,0,0];
  const v = (r, s) => r === s ? [0,0,0] : [1,2,3].map(j => (s[j] - r[j])/(s[0] - r[0])), still = w => { const l = Math.hypot(...w); return l < .03 || l > 40; }, A = v(p, a), B = v(a, b), C = v(b, q);
  for (let j=0;j<3;j++){ if (j === 1){ o[1] = lerp(a[2], b[2], u); continue; } const m0 = still(A) || still(B) ? 0 : (A[j] + B[j])/2*h, m1 = still(C) || still(B) ? 0 : (C[j] + B[j])/2*h; o[j] = (2*u3 - 3*u2 + 1)*a[j+1] + (u3 - 2*u2 + u)*m0 + (3*u2 - 2*u3)*b[j+1] + (u3 - u2)*m1; }
  return V3(...o); };
// ground(X, x, z, y): how high the ground is at x, z, near height y: the top of the highest block under y + 1.2, by its own shape
const TOPS = {}, topOf = b => TOPS[b] ?? (TOPS[b] = b === '~' || !window.WK.isBlk(b) ? 1 : Math.max(...window.BLK.blocks[b].e.map(e => e.mr && e.mr[0] ? 16 - e.f[1] : e.to[1]))/16), LOW = /snow$|carpet|fern|grass$|plant|rod|litter|cluster|bud|vine|torch|banner|sprout|web|chain|lantern|portal|flower|coral|fan$/;
const ground = (X, x, z, y) => { for (let k=Math.ceil(y + 1.2); k>y-24; k--){ const b = X.cell(Math.round(x), k, Math.round(z)); if (b && !LOW.test(b.split('#')[0]) && k - 1 + topOf(b) <= y + 1.3) return k - 1 + topOf(b) + (X.cell(Math.round(x), k + 1, Math.round(z)) === 'snow' ? .125 : 0); } return y; };
// walk(P, K, t, X, {look, face}): a player along such a line, turning into the way; look = a point the head follows, face = one the body turns to
const walk = (P, K, t, X, o={}) => { const p = glide(K, t); if (o.ground !== false){ const f = [[0,0],[.24,0],[-.24,0],[0,.24],[0,-.24]].map(([a, b]) => ground(X, p.x + a, p.z + b, p.y)), y = Math.max(f[0], ...f.filter(v => v - f[0] < .7)); const q = P.gy === undefined || X.dt <= 0 || Math.abs(P.gy - y) > 1.4 ? y : lerp(P.gy, y, 1 - Math.exp(-X.dt*14)); P.gy = q; p.y = q; }
  const d = glide(K, t + .06).sub(glide(K, t - .06)).divideScalar(.12), sp = Math.hypot(d.x, d.z), g = P.g; g.position.copy(p); g.rotation.x = g.rotation.z = 0; g.rotation.order = 'YXZ';
  const at = o.face, want = at ? Math.atan2(at.x - p.x, at.z - p.z) : sp > .3 ? Math.atan2(d.x, d.z) : P.ya ?? 0, now = P.ya ?? want, df = Math.atan2(Math.sin(want - now), Math.cos(want - now));
  P.ya = X.dt > 0 && P.ya !== undefined ? now + df*(1 - Math.exp(-X.dt*9)) : want; g.rotation.y = P.ya; P.ph = X.dt > 0 ? (P.ph || 0) + X.dt*cl(sp/4.2, 0, 1.3) : P.ph || 0;
  P.walk(P.ph, cl(sp/2.6)); P.parts.body.rotation.y = 0; if (o.look) P.look(o.look, o.k ?? 1); else P.parts.head.rotation.set(0, 0, 0); P.sp = sp; return p; };
// reach(P, k, a): the right arm out in front, k 0..1; a = how high
const reach = (P, k, a=1.4) => { const r = P.parts.right_arm.rotation; r.x = lerp(r.x, -a, k); r.z = lerp(r.z, -.05, k); };
// one block of a place that changes: two looks of it, loose, and which one shows. Leave the cell out of the place (keep)
const swap = (X, x, y, z, a, b) => { const m = [a, b].map(n => n && X.blk(n, x, y - .5, z)); m.forEach(q => q && q.traverse(w => { w.castShadow = w.receiveShadow = true; })); const f = on => { m[0] && (m[0].visible = !on); m[1] && (m[1].visible = !!on); }; f(false); f.m = m; return f; };
// a chest whose lid swings: open(0..1)
const chest = (X, x, y, z, ry, id) => { const g = new TH.Group(), B = window.BLK.blocks, els = B[id].e; g.position.set(x, y - 1, z); g.rotation.y = ry; X.s.add(g);
  B[id + '~a'] = {e:[{...els[0], mr:undefined}]}; B[id + '~b'] = {e:els.slice(1).map(e => ({...e, mr:undefined}))}; const base = blk(g, id + '~a', 0, .5, 0), lid = new TH.Group(); lid.position.set(0, 9/16, -7/16); g.add(lid); blk(lid, id + '~b', 0, .5 - 9/16, 7/16);
  g.traverse(m => { m.castShadow = m.receiveShadow = true; }); g.open = k => { lid.rotation.x = -k*1.45; }; return g; };
// an item in the air that others can take up: a picture of it at a point, turning
const thing = (X, icon, s=.05) => { const m = window.WK.itemModel(icon, s); X.s.add(m); m.traverse(q => { q.castShadow = true; }); return m; };
const keep = (...cells) => { const S = new Set(cells.map(c => c.join())); return (x, y, z) => !S.has([x, y, z].join()); };
window.KIT = {ground, glide, walk, reach, swap, chest, thing, keep, face:(P, a) => { P.ya = a; P.g.rotation.y = a; }};
}
