// Pieces the film's sets share: blocks that can come loose, pillars that break, chains that snap, cube clouds.
// Everything here is posed from a time that is passed in, so a scene can be scrubbed and rendered in any order.
{
const {SET, TH, V3, hn, rng, ss, seg, cl, lerp, blk} = window.TR, W = window.WK, {VB} = W;

// blocks in a group of their own, cells [[x, y, z, id], ...] by the same rule as X.put, about the point `o`
SET.loose = (X, cells, o=[0,0,0], parent) => { const g = new TH.Group(), vb = new VB(); for (const [x, y, z, b] of cells) vb.add(x-o[0], y-.5-o[1], z-o[2], b);
  vb.build(g).forEach(m => { m.castShadow = m.receiveShadow = true; }); g.position.set(...o); (parent || X.s).add(g); return g; };

// a stack of blocks that can be knocked down. cells as above; q.floor: height it lands on. Returns {pose(s, dir)}:
// s = seconds since the blow (0 or less: standing), dir = [x, z] the way it was struck
SET.breakable = (X, cells, q={}) => { const whole = SET.loose(X, cells), bits = new TH.Group(), left = cells.slice(), r = rng(q.seed || 7), P = []; X.s.add(bits); bits.visible = false; const fl = q.floor || 0;
  while (left.length){ const c = [left.shift()], n = 1 + (r()*3|0); for (let i=0;i<left.length && c.length<n;) if (c.some(a => Math.abs(a[0]-left[i][0]) + Math.abs(a[1]-left[i][1]) + Math.abs(a[2]-left[i][2]) === 1)) c.push(left.splice(i,1)[0]); else i++;
    const o = [0,1,2].map(k => c.reduce((s, a) => s + a[k], 0)/c.length); o[1] -= .5; const g = SET.loose(X, c, o, bits); P.push({g, o:V3(...o), n:c.length, a:r()*6.283, k:.5+r(), up:r(), w:V3(r()-.5, r()-.5, r()-.5).multiplyScalar(7), yaw:r()*6.283, tall:c.some(a => a[1] !== c[0][1])}); }
  const y0 = Math.min(...cells.map(c => c[1])), y1 = Math.max(...cells.map(c => c[1])), E = new TH.Quaternion(), e = new TH.Euler();
  return {whole, bits, pose(s, dir=[0,1]){ whole.visible = s <= 0; bits.visible = s > 0; if (s <= 0) return;
    for (const p of P){ const h = (p.o.y-y0)/(y1-y0+.01), t0 = h*.22, t = Math.max(0, s-t0), vy = 1.2+p.up*2.6, vx = dir[0]*(1+2.6*p.k*(1-h*.5)) + Math.cos(p.a)*1.5, vz = dir[1]*(1+2.6*p.k*(1-h*.5)) + Math.sin(p.a)*1.5, G = 15, dy = p.o.y-fl-.5, T = (vy + Math.sqrt(vy*vy + 2*G*Math.max(dy, .01)))/G, u = Math.min(t, T), after = Math.max(0, t-T), sl = (1-Math.exp(-after*6))*.16;
      p.g.position.set(p.o.x + vx*(u+sl), Math.max(fl+.46, p.o.y + vy*u - G/2*u*u) + (after > 0 ? Math.abs(Math.sin(Math.min(after*9, Math.PI)))*.16 : 0), p.o.z + vz*(u+sl));
      e.set(p.w.x*u, p.w.y*u, p.w.z*u, 'XYZ'); p.g.quaternion.setFromEuler(e); const land = cl(t/T)**6; e.set(p.tall ? Math.PI/2 : .06*(p.k-1), p.yaw, .08*(p.up-.5), 'YXZ'); p.g.quaternion.slerp(E.setFromEuler(e), land); } }}; };

// a great chain from a to b that can hang, pull taut and snap. pose({t, tight, snap, at}): tight 0..1; snap = seconds since it broke
// (0 or less: whole), at = where along it the break is (0..1); the free ends whip back and fall
SET.chain = (X, a, b, q={}) => { a = V3(...(a.toArray ? a.toArray() : a)); b = V3(...(b.toArray ? b.toArray() : b)); const s = q.size || 1.6, L = a.distanceTo(b), n = q.n || Math.max(6, Math.round(L/(s*.62))), sag = (q.sag ?? .1)*L;
  // one link: a rounded rectangle of four bars, as the game's chain is built, in the Chain Post's dark iron
  const w = s*.36, h = s*.5, d = s*.13, geo = merge([[0,h-d/2,0,w*2,d,d],[0,-h+d/2,0,w*2,d,d],[w-d/2,0,0,d,h*2-d*2,d],[-w+d/2,0,0,d,h*2-d*2,d]]), m = new TH.InstancedMesh(geo, new TH.MeshLambertMaterial({color:q.col || '#4c5568', roughness:.42, metalness:.55, emissive:new TH.Color(q.glow || '#39d8d0'), emissiveIntensity:0}), n); m.castShadow = m.receiveShadow = true; m.frustumCulled = false; X.s.add(m);
  const M = new TH.Matrix4(), Q = new TH.Quaternion(), R = new TH.Quaternion(), up = V3(0,1,0), one = V3(1,1,1), pt = [], C = {mesh:m, a, b, n}; for (let i=0;i<=n;i++) pt.push(V3());
  C.at = u => pt[Math.round(cl(u)*n)].clone();
  C.pose = (o={}) => { const t = o.t || 0, k = o.tight ?? .3, sn = o.snap ?? 0, cut = Math.round((o.at ?? .5)*n), G = sag*(1-k), sh = o.shiver ?? 0;
    for (let i=0;i<=n;i++){ const u = i/n, p = pt[i].copy(a).lerp(b, u), arch = 4*u*(1-u); p.y -= arch*G; p.x += Math.sin(t*.6 + u*5)*arch*.012*L*(1-k) + Math.sin(t*41 + i)*sh*arch; p.y += Math.sin(t*37 + i*1.7)*sh*arch;
      if (sn > 0){ const A = i <= cut, root = A ? a : b, v = A ? u : 1-u, len = v*L, dir = V3().subVectors(A ? b : a, root).normalize(), fall = ss(cl((sn - v*.12)/1.15)), back = Math.max(0, Math.sin(cl(sn/.75)*Math.PI))*v, hang = V3(root.x + dir.x*len*.05, root.y - len, root.z + dir.z*len*.05); if (o.floor !== undefined && hang.y < o.floor){ const over = o.floor - hang.y; hang.y = o.floor + s*.1; hang.x += dir.x*over*.8; hang.z += dir.z*over*.8; }
        p.lerp(hang, fall); p.addScaledVector(dir, -back*L*.1); p.y += back*L*.09*(1+Math.sin(v*9 - sn*14)*.5); p.x += Math.sin(v*8 - sn*11)*L*.03*v*Math.exp(-sn*1.6)*cl(sn*6); } }
    for (let i=0;i<n;i++){ const p = pt[i], e = pt[i+1], v = V3().subVectors(e, p), l = v.length() || 1e-4; Q.setFromUnitVectors(up, v.divideScalar(l)); R.setFromAxisAngle(up, i%2 ? Math.PI/2 : 0); const gone = sn > 0 && i === cut; one.setScalar(gone ? .0001 : 1); if (!gone) one.y = Math.min(1.5, l/(s*.62)); M.compose(p.lerp(e, .5).clone(), Q.multiply(R), one); m.setMatrixAt(i, M); pt[i].copy(i ? pt[i] : a); } m.instanceMatrix.needsUpdate = true; m.material.emissiveIntensity = o.glow ?? 0; };
  C.pose({}); return C; };
function merge(B){ const P = [], N = [], I = []; for (const [x,y,z,w,h,d] of B){ const g = new TH.BoxGeometry(w,h,d), o = P.length/3; g.translate(x,y,z); P.push(...g.attributes.position.array); N.push(...g.attributes.normal.array); for (const i of g.index.array) I.push(i+o); } const g = new TH.BufferGeometry(); g.setAttribute('position', new TH.Float32BufferAttribute(P,3)); g.setAttribute('normal', new TH.Float32BufferAttribute(N,3)); g.setIndex(I); return g; }

// an Eye set in a frame: x, y, z is its middle
SET.eye = (X, x, y, z, col='#6ff5cf', s=1) => { const g = new TH.Group(), box = (w,h,d,c,z,b) => { const m = new TH.Mesh(new TH.BoxGeometry(w*s,h*s,d*s), b ? new TH.MeshBasicMaterial({color:c}) : new TH.MeshLambertMaterial({color:c})); m.position.z = z*s; g.add(m); return m; }; box(.5,.5,.2,'#1f6b58',0); g.ir = box(.34,.34,.06,col,.11,1); box(.09,.3,.04,'#04201a',.14,1); g.col = new TH.Color(col); g.light = k => g.ir.material.color.copy(g.col).multiplyScalar(k); g.position.set(x,y,z); X.s.add(g); return g; };
}
