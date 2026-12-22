// Blocky 3D mockups for the book. One shared WebGL renderer draws every visible view.
{
const TH = THREE;
const RM = matchMedia('(prefers-reduced-motion: reduce)').matches;
// The scenes' core blocks, as real block ids (see blk/bgeo below). void stays a colour.
const C = {es:'end_stone', es2:'end_stone', obs:'obsidian', pur:'purpur_block', pur2:'purpur_pillar', grass:'grass_block', dirt:'dirt', brick:'stone_bricks', brick2:'cracked_stone_bricks', frame:'end_portal_frame', chorus:'chorus_plant', chfl:'chorus_flower', sculk:'sculk', void:'#0b0716'};

function rng(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
const hn = (x,z,s) => { const v = Math.sin(x*127.1+z*311.7+s*74.7)*43758.5453; return v - Math.floor(v); };

// grey noise textures, tinted by material colour
const TX = {};
function ntex(j){
  const k = j; if (TX[k]) return TX[k];
  const c = document.createElement('canvas'); c.width = c.height = 16;
  const x = c.getContext('2d'), r = rng(7 + Math.round(j*100));
  for (let i=0;i<16;i++) for (let k2=0;k2<16;k2++){ const v = Math.round(255*(1 - r()*j)); x.fillStyle = `rgb(${v},${v},${v})`; x.fillRect(i,k2,1,1); }
  const t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false;
  return TX[k] = t;
}
let TAG = '', REG = null;
const MS = {};
function M(c, o={}){
  const k = [c, o.op||1, o.glow?1:0, o.j||'', o.add?1:0, o.flat?1:0, TAG].join('|');
  if (MS[k]) return MS[k];
  const p = {color: new TH.Color(bcol(c))};
  if (!o.flat) p.map = ntex(o.j ?? .16);
  const m = o.glow ? new TH.MeshBasicMaterial(p) : new TH.MeshLambertMaterial(p);
  if ((o.op||1) < 1){ m.transparent = true; m.opacity = o.op; m.depthWrite = false; }
  if (o.add) m.blending = TH.AdditiveBlending;
  m.userData.base = p.color.clone();
  if (REG) REG.push(m);
  return MS[k] = m;
}
const BG = new TH.BoxGeometry(1,1,1);
function bx(g,x,y,z,w,h,d,c,o={}){
  if (isBlk(c) && !o.glow && !o.flat){
    // a block id: one block (any equal size) draws its real model; any other box tiles the block's textures
    if (Math.abs(w-h) < .02 && Math.abs(h-d) < .02) return blk(g, c, x, y, z, {s:w, op:o.op});
    const {geo, mat} = tiledBox(c, w, h, d, o), m = new TH.Mesh(geo, mat); m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m;
  }
  const m = new TH.Mesh(BG, M(c,o)); m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m; }
// ---------- real blocks, textures and particles (blocks.js, made by scripts/book-blocks.py) ----------
// A colour string ('#rrggbb') draws as before. A block id ('end_stone', 'purpur_pillar', 'drift_crystal', 'minecraft:x'
// where a mod block shares the name) draws the game's own model and textures: vb.add(x,y,z,'end_stone'),
// bx(g,x,y,z,w,h,d,'purpur_block') (a non-unit box tiles the texture per block), blk(g,'lantern',x,y,z).
const isBlk = c => typeof c === 'string' && !!(window.BLK && window.BLK.blocks[c]);
const BTX = {}, BCV = {}, BAVG = {};
// a texture's pixels as a canvas (first frame), decoded once
function bcanvas(k){
  if (BCV[k]) return BCV[k];
  const [pal, s, w] = window.BLK.tex[k], h = s.length / w, cv = document.createElement('canvas'); cv.width = w; cv.height = h;
  const x = cv.getContext('2d'), id = x.createImageData(w, h); let r=0, g=0, b=0, n=0;
  for (let i=0;i<s.length;i++){ let q = s.charCodeAt(i); q = (q === 126 ? 92 : q) - 35; const c = pal[q]; if (!c) continue;
    const v = parseInt(c.slice(0,6),16), a = c.length > 6 ? parseInt(c.slice(6),16) : 255;
    id.data[i*4] = v>>16; id.data[i*4+1] = (v>>8)&255; id.data[i*4+2] = v&255; id.data[i*4+3] = a; r += v>>16; g += (v>>8)&255; b += v&255; n++; }
  x.putImageData(id, 0, 0);
  if (n) BAVG[k] = '#' + [r,g,b].map(v => Math.round(v/n).toString(16).padStart(2,'0')).join('');
  cv.userData = {cut: pal.includes(''), soft: pal.some(c => c.length > 6)};
  return BCV[k] = cv;
}
function texOf(cv, rep){
  const t = new TH.CanvasTexture(cv); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false;
  if (rep) t.wrapS = t.wrapT = TH.RepeatWrapping; return t;
}
function btex(k, rep){ const key = k + (rep ? '|r' : ''); return BTX[key] || (BTX[key] = texOf(bcanvas(k), rep)); }
// the block's average colour (its top face), for lines, discs and labels that stand for it
function bcol(c){
  if (!isBlk(c)) return c;
  const e = window.BLK.blocks[c].e, f = e[0].fc.u || e[0].fc.n || Object.values(e[0].fc)[0];
  bcanvas(f.t); return BAVG[f.t] || '#888888';
}
// one material per block: soft alpha makes it transparent, cut-outs use alphaTest, light-giving blocks glow a little
function bmat(map, cut, soft, glow, o={}){
  const p = {map, side:TH.DoubleSide};
  if (cut) p.alphaTest = .5;
  if (soft || (o.op||1) < 1){ p.transparent = true; p.depthWrite = false; p.alphaTest = .02; }
  if (glow){ p.emissive = new TH.Color('#ffffff'); p.emissiveMap = map; p.emissiveIntensity = .3; }
  const m = new TH.MeshLambertMaterial(p); if ((o.op||1) < 1) m.opacity = o.op;
  m.userData.base = m.color.clone();
  if (REG) REG.push(m);
  return m;
}
const BGEO = {}, BATL = {};
// a block's textures side by side in one canvas (tinted faces get their own tinted copy), so the block is one material
function batlas(name){
  if (BATL[name]) return BATL[name];
  const B = window.BLK.blocks[name], tiles = [], at = {};
  for (const e of B.e) for (const d in e.fc){ const f = e.fc[d], k = f.t + (f.tint && B.tint ? '|' + B.tint : ''); if (!(k in at)){ at[k] = tiles.length; tiles.push([f.t, f.tint && B.tint ? '#' + B.tint : '']); } }
  let W = 0, H = 0, cut = false, soft = false; const pos = [];
  for (const [t] of tiles){ const cv = bcanvas(t); pos.push(W); W += cv.width; H = Math.max(H, cv.height); cut = cut || cv.userData.cut; soft = soft || cv.userData.soft; }
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const x = cv.getContext('2d');
  tiles.forEach(([t, tint], i) => {
    const src = bcanvas(t); x.drawImage(src, pos[i], 0);
    if (tint){ x.save(); x.beginPath(); x.rect(pos[i], 0, src.width, src.height); x.clip(); x.globalCompositeOperation = 'multiply'; x.fillStyle = tint; x.fillRect(pos[i], 0, src.width, src.height); x.globalCompositeOperation = 'destination-in'; x.drawImage(src, pos[i], 0); x.restore(); }
  });
  return BATL[name] = {cv, at, pos, W, H, cut, soft, tiles, tex: texOf(cv)};
}
// one block's model as a geometry plus its material; centred on the origin, 1 unit per block
function bgeo(name, o={}){
  const key = name + '|' + (o.op||1) + '|' + TAG; if (BGEO[key]) return BGEO[key];
  const B = window.BLK.blocks[name], A = batlas(name), pos = [], nor = [], uv = [], geo = new TH.BufferGeometry();
  const P = (x,y,z) => new TH.Vector3(x/16-.5, y/16-.5, z/16-.5);
  let vi = 0;
  for (const e of B.e){
    const [fx,fy,fz] = e.f, [tx,ty,tz] = e.to;
    const Q = {u:[P(fx,ty,fz),P(tx,ty,fz),P(tx,ty,tz),P(fx,ty,tz),[0,1,0]], d:[P(fx,fy,tz),P(tx,fy,tz),P(tx,fy,fz),P(fx,fy,fz),[0,-1,0]],
      n:[P(tx,ty,fz),P(fx,ty,fz),P(fx,fy,fz),P(tx,fy,fz),[0,0,-1]], s:[P(fx,ty,tz),P(tx,ty,tz),P(tx,fy,tz),P(fx,fy,tz),[0,0,1]],
      w:[P(fx,ty,fz),P(fx,ty,tz),P(fx,fy,tz),P(fx,fy,fz),[-1,0,0]], e:[P(tx,ty,tz),P(tx,ty,fz),P(tx,fy,fz),P(tx,fy,tz),[1,0,0]]};
    let q = null, O = null, sc = null;
    if (e.rot){ const [ax, ang, org, re] = e.rot; q = new TH.Quaternion().setFromAxisAngle(V3(ax==='x'?1:0, ax==='y'?1:0, ax==='z'?1:0), ang*Math.PI/180); O = P(...org);
      if (re){ const k = 1/Math.cos(Math.abs(ang)*Math.PI/180); sc = V3(ax==='x'?1:k, ax==='y'?1:k, ax==='z'?1:k); } }
    for (const d in e.fc){
      const f = e.fc[d], c = Q[d]; if (!c) continue;
      const ti = A.at[f.t + (f.tint && B.tint ? '|' + B.tint : '')], tw = bcanvas(f.t).width, th = bcanvas(f.t).height;
      const [u1,v1,u2,v2] = f.uv, cu = [[u1,v1],[u2,v1],[u2,v2],[u1,v2]], k = ((f.r||0)/90)|0;
      const vs = c.slice(0,4).map(v => { v = v.clone(); if (q){ v.sub(O); if (sc) v.multiply(sc); v.applyQuaternion(q).add(O); } return v; });
      const nv = V3(...c[4]); if (q) nv.applyQuaternion(q);
      // the blockstate's own x/y turn of the model (chorus stems, stairs, facing blocks), about the block centre
      if (e.mr){ const mq = new TH.Quaternion().setFromEuler(new TH.Euler(-e.mr[0]*Math.PI/180, -e.mr[1]*Math.PI/180, 0, 'YXZ')); vs.forEach(v => v.applyQuaternion(mq)); nv.applyQuaternion(mq); }
      for (let i=0;i<4;i++){ pos.push(vs[i].x, vs[i].y, vs[i].z); nor.push(nv.x, nv.y, nv.z); const t = cu[(i + 4 - k) % 4];
        // pulled in by a hair from the tile's edge so the neighbouring tile in the atlas never bleeds in
        const eu = (t[0] === Math.min(u1,u2) ? .02 : t[0] === Math.max(u1,u2) ? -.02 : 0), ev = (t[1] === Math.min(v1,v2) ? .02 : t[1] === Math.max(v1,v2) ? -.02 : 0);
        uv.push((A.pos[ti] + (t[0]+eu)/16*tw)/A.W, 1 - ((t[1]+ev)/16*th)/A.H); }
      vi += 4;
    }
  }
  const idx = []; for (let qq=0;qq<vi;qq+=4) idx.push(qq, qq+2, qq+1, qq, qq+3, qq+2);
  geo.setIndex(idx); geo.setAttribute('position', new TH.Float32BufferAttribute(pos,3)); geo.setAttribute('normal', new TH.Float32BufferAttribute(nor,3)); geo.setAttribute('uv', new TH.Float32BufferAttribute(uv,2));
  return BGEO[key] = {geo, mat: bmat(A.tex, A.cut, A.soft, !!B.glow, o)};
}
// one real block, its model centred at x,y,z (o.ry turns it, o.s scales it)
function blk(g, name, x, y, z, o={}){
  const {geo, mat} = bgeo(name, o), m = new TH.Mesh(geo, mat);
  m.position.set(x,y,z); if (o.ry) m.rotation.y = o.ry; if (o.s) m.scale.setScalar(o.s); g.add(m); return m;
}
// a box of any size wearing a block's texture at one texture per block (walls, slabs and pillars drawn as one box).
// One material per box: a flat box shows the block's top texture, any other its side texture.
const TBG = {}, TBM = {};
function tiledBox(name, w, h, d, o={}){
  const B = window.BLK.blocks[name], f = B.e[0].fc, flat = h < Math.min(w, d)*.5;
  const fc = (flat ? f.u : f.n || f.s) || f.u || Object.values(f)[0], tint = fc.tint && B.tint ? '#' + B.tint : '';
  const gk = [w,h,d].join('|'), mk = [fc.t, tint, o.op||1, TAG].join('|');
  if (!TBG[gk]){ const geo = new TH.BoxGeometry(1,1,1), uv = geo.attributes.uv, dims = [[d,h],[d,h],[w,d],[w,d],[w,h],[w,h]];
    for (let fi=0; fi<6; fi++) for (let i=0;i<4;i++){ const j = fi*4+i; uv.setXY(j, uv.getX(j)*Math.max(1,Math.round(dims[fi][0])), uv.getY(j)*Math.max(1,Math.round(dims[fi][1]))); }
    TBG[gk] = geo; }
  if (!TBM[mk]){ const cv = bcanvas(fc.t); let src = cv;
    if (tint){ src = document.createElement('canvas'); src.width = cv.width; src.height = cv.height; const x = src.getContext('2d'); x.drawImage(cv,0,0); x.globalCompositeOperation = 'multiply'; x.fillStyle = tint; x.fillRect(0,0,cv.width,cv.height); x.globalCompositeOperation = 'destination-in'; x.drawImage(cv,0,0); }
    TBM[mk] = bmat(texOf(src, 1), cv.userData.cut, cv.userData.soft, !!B.glow, o); }
  return {geo: TBG[gk], mat: TBM[mk]};
}
// a real particle sprite field: n sprites of a vanilla or mod particle around the origin (spread r), tinted col
function pfx(s, kind, o={}){
  const ks = (window.BLK.particles[kind] || window.BLK.particles.portal), n = o.n || 40, r = rng(o.seed || 5), R = o.r ?? 1.5;
  const g = new TH.Group(); g.userData.parts = [];
  const mats = ks.map(k => { const m = new TH.SpriteMaterial({map:btex(k), color:o.col || '#ffffff', transparent:true, depthWrite:false, blending:o.add === false ? TH.NormalBlending : TH.AdditiveBlending}); if (REG) REG.push(m); return m; });
  for (let i=0;i<n;i++){
    const sp = new TH.Sprite(mats[(r()*mats.length)|0]), v = V3(r()-.5, r()-.5, r()-.5).normalize().multiplyScalar(R*(.3 + r()*.7));
    sp.position.copy(v); sp.scale.setScalar((o.size || .25)*(.6 + r()*.8)); sp.userData.v = v; g.add(sp); g.userData.parts.push(sp);
  }
  g.userData.mats = mats; s.add(g); return g;
}
class VB {
  constructor(){ this.m = new Map(); }
  add(x,y,z,c,o){ const k = c+'|'+(o?JSON.stringify(o):''); let e = this.m.get(k); if(!e){ e = {c,o,p:[]}; this.m.set(k,e); } e.p.push(x,y,z); }
  build(g,s=1){
    const geo = s===1 ? BG : new TH.BoxGeometry(s,s,s), Mx = new TH.Matrix4(), out = [];
    for (const {c,o,p} of this.m.values()){
      const n = p.length/3, bl = isBlk(c) && !(o && (o.glow || o.flat)) && bgeo(c, o || {});
      const im = bl ? new TH.InstancedMesh(s === 1 ? bl.geo : bl.geo.clone().scale(s,s,s), bl.mat, n) : new TH.InstancedMesh(geo, M(c,o), n);
      for (let i=0;i<n;i++){ Mx.makeTranslation(p[i*3]*s, p[i*3+1]*s, p[i*3+2]*s); im.setMatrixAt(i, Mx); }
      im.frustumCulled = false; g.add(im); out.push(im);
    }
    return out;
  }
}
function island(vb,cx,cy,cz,r,top,seed,o={}){
  for (let x=-Math.ceil(r); x<=Math.ceil(r); x++) for (let z=-Math.ceil(r); z<=Math.ceil(r); z++){
    const d = Math.hypot(x,z), n = hn(x+cx, z+cz, seed);
    if (d > r - .3 + (n-.5)*1.4) continue;
    const t = 1 - d/(r+1), depth = Math.max(1, Math.round(t*t*r*1.5 + n*2)), dir = o.inv ? 1 : -1;
    const tc = typeof top === 'function' ? top(x,z,n,d) : top;
    if (tc) vb.add(cx+x, cy, cz+z, tc);
    for (let k=1;k<=depth;k++) vb.add(cx+x, cy+dir*k, cz+z, hn(x,k,z+seed) > .55 ? C.es2 : C.es);
  }
}
// ---------- real chorus, pith trees, wells and the tear sea (book scenes; drawn from the game's own blocks) ----------
// Chorus as the game draws it: chorus_plant's multipart is an 8px core plus an 8px arm to each connected neighbour
// (plant, flower, or the ground under the lowest block); flowers are the real chorus_flower model.
const CHT = {plain:['chorus_plant','chorus_flower'], stable:['stabilised_chorus_plant','stabilised_chorus_flower'], unstable:['unstable_chorus_plant','unstable_chorus_flower']};
const CHG = {}, CHM = {}, CHN = [[0,1,0],[0,-1,0],[0,0,-1],[0,0,1],[-1,0,0],[1,0,0]];
// the plant's geometry for one connection mask (bits: up, down, north, south, west, east), 1 unit per block, centred
function chorusGeo(mask){
  if (CHG[mask]) return CHG[mask];
  const pos = [], nor = [], uv = [], idx = [];
  // a box in pixels; skip = faces left out (by direction index) where it meets the core or an arm
  const box = (a, b, skip) => {
    const F = [[0,[0,1,0]],[1,[0,-1,0]],[2,[0,0,-1]],[3,[0,0,1]],[4,[-1,0,0]],[5,[1,0,0]]];
    for (const [d, n] of F){ if (skip.includes(d)) continue;
      const ax = n[0] ? 0 : n[1] ? 1 : 2, at = (n[ax] > 0 ? b : a)[ax], u = ax === 0 ? 2 : 0, v = ax === 1 ? 2 : 1;
      const q = [[a[u],a[v]],[b[u],a[v]],[b[u],b[v]],[a[u],b[v]]], base = pos.length/3;
      for (const [cu, cv] of q){ const p = [0,0,0]; p[ax] = at; p[u] = cu; p[v] = cv;
        pos.push(p[0]/16-.5, p[1]/16-.5, p[2]/16-.5); nor.push(...n);
        uv.push(ax === 1 ? p[0]/16 : ax === 0 ? p[2]/16 : p[0]/16, ax === 1 ? 1 - p[2]/16 : p[1]/16); }
      // wind each quad to face outward
      const e1 = [0,1,2].map(i => pos[(base+1)*3+i] - pos[base*3+i]), e2 = [0,1,2].map(i => pos[(base+2)*3+i] - pos[base*3+i]);
      const cr = [e1[1]*e2[2]-e1[2]*e2[1], e1[2]*e2[0]-e1[0]*e2[2], e1[0]*e2[1]-e1[1]*e2[0]];
      if (cr[0]*n[0] + cr[1]*n[1] + cr[2]*n[2] > 0) idx.push(base, base+1, base+2, base, base+2, base+3); else idx.push(base, base+2, base+1, base, base+3, base+2);
    }
  };
  const opp = d => d ^ 1, core = [];
  for (let d=0; d<6; d++) if (mask & (1<<d)) core.push(d);
  box([4,4,4], [12,12,12], core);
  const arms = [[[4,12,4],[12,16,12]],[[4,0,4],[12,4,12]],[[4,4,0],[12,12,4]],[[4,4,12],[12,12,16]],[[0,4,4],[4,12,12]],[[12,4,4],[16,12,12]]];
  for (const d of core) box(arms[d][0], arms[d][1], [opp(d)]);
  const geo = new TH.BufferGeometry(); geo.setIndex(idx);
  geo.setAttribute('position', new TH.Float32BufferAttribute(pos,3)); geo.setAttribute('normal', new TH.Float32BufferAttribute(nor,3)); geo.setAttribute('uv', new TH.Float32BufferAttribute(uv,2));
  return CHG[mask] = geo;
}
function chorusMat(type){
  const id = CHT[type][0], k = id + '|' + TAG; if (CHM[k]) return CHM[k];
  const f = window.BLK.blocks[id].e[0].fc, t = (f.n || Object.values(f)[0]).t;
  const m = new TH.MeshLambertMaterial({map:btex(t), alphaTest:.5, side:TH.DoubleSide}); m.userData.base = m.color.clone();
  if (REG) REG.push(m); return CHM[k] = m;
}
// a set of chorus blocks: add(x,y,z,'p'|'f'), then build(g) puts them in g (1 unit per block, centred on integer coords)
class CVB {
  constructor(type='plain'){ this.t = CHT[type] ? type : 'plain'; this.c = new Map(); }
  add(x,y,z,k='p'){ this.c.set(x+','+y+','+z, {x,y,z,k}); return this; }
  build(g){
    const has = (x,y,z) => this.c.has(x+','+y+','+z), groups = new Map(), fl = [], Mx = new TH.Matrix4(); let minY = Infinity;
    for (const c of this.c.values()) if (c.k === 'p') minY = Math.min(minY, c.y);
    for (const c of this.c.values()){
      if (c.k === 'f'){ fl.push(c); continue; }
      let m = 0; CHN.forEach(([dx,dy,dz],i) => { if (has(c.x+dx,c.y+dy,c.z+dz)) m |= 1<<i; });
      if (c.y === minY) m |= 2;
      if (!groups.has(m)) groups.set(m, []); groups.get(m).push(c);
    }
    const out = [], put = (geo, mat, cs) => { const im = new TH.InstancedMesh(geo, mat, cs.length); cs.forEach((c,i) => { Mx.makeTranslation(c.x, c.y, c.z); im.setMatrixAt(i, Mx); }); im.frustumCulled = false; g.add(im); out.push(im); };
    for (const [m, cs] of groups) put(chorusGeo(m), chorusMat(this.t), cs);
    if (fl.length){ const {geo, mat} = bgeo(CHT[this.t][1]); put(geo, mat, fl); }
    return out;
  }
}
// grows a wild chorus plant the way vanilla's ChorusFlowerBlock.generatePlant does (a stem with branching arms, flowers on the tips)
function chorusGrow(cv, x, y, z, r, size=6, depth=0){
  const h = 1 + ((r()*Math.min(4, size))|0);
  for (let k=0;k<h;k++) cv.add(x, y+k, z);
  const top = y + h - 1; let branched = false;
  if (depth < 4 && size > 1){
    const n = (r()*4|0) + (depth === 0 ? 1 : 0);
    for (let i=0;i<n;i++){ const [dx,dz] = [[1,0],[-1,0],[0,1],[0,-1]][(r()*4)|0], bx_ = x+dx, bz = z+dz;
      if (cv.c.has(bx_+','+top+','+bz) || cv.c.has(bx_+','+(top+1)+','+bz)) continue;
      cv.add(bx_, top, bz); chorusGrow(cv, bx_, top+1, bz, r, size-1, depth+1); branched = true; }
  }
  if (!branched) cv.add(x, top+1, z, 'f');
}
// a pith tree as ChorusTreeFeature.great grows it (the candelabra): a 3x3 Chorus Pith trunk round an amethyst geode,
// a one-wide centre leader, side leaders out and up, a Pith Joint on every tip with the type's chorus on it, Driftvine
// under the legs and litter round the foot. Base at x,y,z (the ground block under it is y-1); h is the centre leader's height.
function pithTree(g, x, y, z, h=12, o={}){
  const t = new TH.Group(); t.position.set(x,y,z); g.add(t);
  const r = rng(o.seed || (Math.abs(x*31 + z*17 + h)|0) + 3), vb = new VB(), cv = new CVB(o.type || 'plain');
  if (h < 9){ // the fork: a one-wide Pith stalk with a stub and a chorus crown
    for (let k=0;k<h;k++) vb.add(0,k,0,'chorus_pith');
    const [dx,dz] = [[1,0],[-1,0],[0,1],[0,-1]][(r()*4)|0], sy = Math.max(1, h-3);
    const m = blk(t,'chorus_pith',dx,sy,dz); if (dx) m.rotation.z = Math.PI/2; else m.rotation.x = Math.PI/2;
    vb.add(dx,sy+1,dz,'pith_joint'); chorusGrow(cv, dx, sy+2, dz, r, 2);
    vb.add(0,h,0,'pith_joint'); chorusGrow(cv, 0, h+1, 0, r, 4);
    vb.build(t); cv.build(t); return t;
  }
  const core = Math.max(3, Math.min(5, Math.round(h*.3))), trunk = core + 2;
  for (let dy=0; dy<h; dy++){ const reach = dy === 0 ? 4 : dy < trunk ? 2 : 0;
    for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ const d2 = dx*dx+dz*dz; if (d2 > reach) continue;
      let b = 'chorus_pith';
      if (dy >= 1 && dy <= core){ if (d2 === 0) b = dy === 1 || dy === core ? 'amethyst_block' : dy === 2 ? 'amethyst_cluster' : null; else if (d2 === 1 && dy === 2 && dx === 1) b = 'budding_amethyst'; }
      if (b) vb.add(dx,dy,dz,b); } }
  const leg = (bx_,by,bz,ax) => { const m = blk(t,'chorus_pith',bx_,by,bz); if (ax === 'x') m.rotation.z = Math.PI/2; else m.rotation.x = Math.PI/2; };
  const tip = (bx_,by,bz,size) => { vb.add(bx_,by,bz,'pith_joint'); chorusGrow(cv, bx_, by+1, bz, r, size); };
  // roots out from the foot
  for (const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]) if (r() > .35) leg(dx*3, 0, dz*3, dx ? 'x' : 'z');
  // side leaders: a leg out of the trunk's top layer, then up, shorter than the centre
  const dirs = [[1,0],[-1,0],[0,1],[0,-1]].sort(() => r() - .5), n = o.leaders ?? 3, maxUp = h - trunk - 2;
  for (let a=0; a<n && maxUp >= 2; a++){ const [dx,dz] = dirs[a], out = 2 + (r()*2|0); let px = 0, pz = 0;
    for (let i=2;i<=out;i++){ px = dx*i; pz = dz*i; leg(px, trunk-1, pz, dx ? 'x' : 'z');
      if (r() < .5){ const len = 1 + (r()*3|0); for (let k=1;k<=len;k++) blk(t, 'driftvine_plant', px, trunk-1-k, pz); } }
    const up = Math.max(2, Math.floor(maxUp/2)) + (r()*Math.max(1, maxUp - Math.floor(maxUp/2))|0);
    for (let k=0;k<up;k++) vb.add(px, trunk+k, pz, 'chorus_pith');
    tip(px, trunk+up, pz, 3); }
  tip(0, h, 0, o.crown || 5);
  if (o.litter !== false) for (let i=0;i<14;i++){ const lx = Math.round((r()-.5)*10), lz = Math.round((r()-.5)*10); if (lx*lx+lz*lz > 4 && lx*lx+lz*lz < 26) blk(t, o.type === 'stable' ? 'stable_chorus_litter' : o.type === 'unstable' ? 'unstable_chorus_litter' : 'chorus_litter', lx, 0, lz); }
  vb.build(t); cv.build(t);
  return t;
}
// a Void Well as FirstWellPiece.well builds it: the Well Heart in a 3x3 of Void Well (half blocks), a 5x5 rim of worn
// end stone bricks, and an apron of worn end stone, cracked bricks and cobbled void slate fraying out into the ground.
// wellTop(x,z) is the top block at (x,z) from the well's centre: an id, null (the heart left out: o.heart === false, for a
// scene that animates its own), or undefined off the well. Use it in an island's top function, or voidWell() on flat ground.
function wellTop(x, z, o={}){
  const s = o.seed || 5, ax = Math.abs(x), az = Math.abs(z);
  if (ax <= 1 && az <= 1) return x || z ? 'void_well' : o.heart === false ? null : 'well_heart';
  if (ax <= 2 && az <= 2){ const q = hn(x,z,s); return o.old && ax === 2 && az === 2 ? 'polished_void_slate' : q < .18 ? 'end_stone' : q < .45 ? 'cracked_end_stone_bricks' : q < .6 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'; }
  if (o.apron === false) return undefined;
  const d = Math.hypot(x,z), q = hn(x+9,z,s);
  if (d > 4.6 || hn(x,z+5,s) < (d-2.5)/3) return undefined;
  return q < .45 ? 'worn_end_stone' : q < .7 ? 'cracked_end_stone_bricks' : q < .85 ? 'cobbled_void_slate' : 'end_stone';
}
function voidWell(vb, cx, cy, cz, o={}){
  for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ const b = wellTop(x,z,o); if (b) vb.add(cx+x, cy, cz+z, b); }
}
// the void-tear sea: the void tears fluid as the game draws it (water_still tinted the sea's own near-black violet, #2A0E4A),
// one texture per block; returns the mesh (its map offset can drift)
function tearSea(size, col){
  const t = texOf(bcanvas('v:water_still'), 1); t.repeat.set(size, size);
  return new TH.Mesh(new TH.PlaneGeometry(size, size), new TH.MeshBasicMaterial({map:t, color:col || '#3a1a66'}));
}
function tearBox(g, x, y, z, w, h, d, col){
  const t = texOf(bcanvas('v:water_still'), 1); t.repeat.set(Math.max(1, Math.round(w)), Math.max(1, Math.round(d)));
  const m = new TH.Mesh(BG, new TH.MeshLambertMaterial({map:t, color:col || '#6a3aaa', emissive:'#1a0a30', transparent:true, opacity:.92}));
  m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m;
}
// a void-tear pool over a set of [x,y,z] cells (one material, instanced)
function tearPool(g, cells, h=.8){
  const t = texOf(bcanvas('v:water_still'), 1), mat = new TH.MeshLambertMaterial({map:t, color:'#5a2e96', emissive:'#1a0a30', transparent:true, opacity:.92});
  const im = new TH.InstancedMesh(new TH.BoxGeometry(1,h,1), mat, cells.length), Mx = new TH.Matrix4();
  cells.forEach(([x,y,z],i) => { Mx.makeTranslation(x, y - (1-h)/2, z); im.setMatrixAt(i, Mx); }); im.frustumCulled = false; g.add(im); return im;
}
// one real particle sprite (portal, end_rod, dragon_breath...), for trails and puffs that move one by one; its own material
function spark(g, kind, col, size=.35){
  const ks = window.BLK.particles[kind] || window.BLK.particles.portal;
  const m = new TH.Sprite(new TH.SpriteMaterial({map:btex(ks[Math.min(ks.length-1, 2)]), color:col || '#ffffff', transparent:true, depthWrite:false, blending:TH.AdditiveBlending}));
  m.scale.setScalar(size); g.add(m); return m;
}
// a domain's ground life on an island top: domain coral, coral fans and Breathblooms (in an island top function: plant(vb,x,y,z,n))
const plant = (vb, x, y, z, n) => vb.add(x, y, z, n > .975 ? 'domain_coral_fan' : n > .955 ? 'domain_coral' : 'breathbloom');
// Sky light from above, warm bounce from the ground, a key light with shadows (sized to the scene in relight) and a violet rim.
function lights(s, a=.75, d=.85){
  s.add(new TH.AmbientLight('#cfd6ff', a*.42), new TH.HemisphereLight('#a9c6f0', '#5a4a34', a*.4));
  const l = new TH.DirectionalLight('#fff3e0', d*.86); l.position.set(6,12,8); s.add(l); s.userData.key = l;
  const l2 = new TH.DirectionalLight('#9d86ff', .45); l2.position.set(-8,3,-9); s.add(l2);
}
// The finish every plain scene gets: the End's own dark cyan sky (abyss_sky.fsh through WK.dome), shadows, the film look.
function relight(S){
  const s = S.scene, k = s.userData.key, b = s.background; if (S.grade !== undefined || s.userData.plain) return S;
  S.grade = .75; S.bloom = S.bloom || .3;
  if (b && b.isColor && b.r + b.g + b.b < .45 && b.b <= .2) s.background = new TH.Color('#06141a');
  if (s.userData.dome && window.WK.dome) window.WK.dome(s, new TH.Color(s.userData.dome[0]).multiplyScalar(1.5), new TH.Color(s.userData.dome[1]));
  const cast = () => s.traverse(o => { const m = o.material; if (o.isMesh && m && !Array.isArray(m) && m.isMeshLambertMaterial && !(m.transparent && m.opacity < .95)) o.castShadow = o.receiveShadow = true; });
  cast(); setTimeout(cast, 2500);
  if (k){
    const box = new TH.Box3(); s.updateMatrixWorld(true); s.traverse(o => { if (o.isMesh && o.castShadow && o.geometry){ if (!o.geometry.boundingBox) o.geometry.computeBoundingBox(); const q = o.geometry.boundingBox.clone().applyMatrix4(o.matrixWorld); if (Math.abs(q.max.x) < 200) box.union(q); } });
    if (!box.isEmpty()){ const c = box.getCenter(V3()), h = Math.min(60, box.getSize(V3()).length()*.5), dir = k.position.clone().normalize();
      k.position.copy(c).addScaledVector(dir, h + 20); k.target.position.copy(c); s.add(k.target); k.castShadow = true;
      Object.assign(k.shadow.camera, {left:-h, right:h, top:h, bottom:-h, near:1, far:h*2 + 40}); k.shadow.mapSize.set(1024, 1024); k.shadow.bias = -.0015; k.shadow.normalBias = Math.max(.03, h/400); }
  }
  return S;
}
const V3 = (x,y,z) => new TH.Vector3(x,y,z);
function cloudBoxes(g, n, R, y, col, op, seed, inner=0){
  const r = rng(seed), out = [];
  for (let i=0;i<n;i++){
    const a = r()*Math.PI*2, d = inner + Math.sqrt(r())*(R-inner);
    const m = bx(g, Math.cos(a)*d, y + (r()-.5)*1.2, Math.sin(a)*d, 2+r()*4, .6+r()*.6, 2+r()*4, col, {op, flat:1});
    m.userData.v = (r()-.5)*.4; out.push(m);
  }
  return out;
}

// ---------- creature and object models: the game's own ----------
// Every model function here draws the real thing, under the name the scenes already call: a mod creature from
// creatures/<id>.js (its GeckoLib model, texture and clips, as in the Creature models chapter), a vanilla mob from
// creatures/vanilla.js (scripts/book-vanilla-mobs.py: player, zombie, enderman, endermite, shulker, cat, elytra) or the
// mod's real blocks. A creature returns its Group at once and fills it when its file has loaded (mobLoad caches the
// data, mobBuild the geometry and texture, so many copies cost one download). Sizes are the game's (1 unit = 1 block)
// except the dragons, drawn at two thirds so they keep the scenes' old framing (scenes scale them freely anyway).
// userData: anim(t) plays its idle (or swim/fly), play(clip, t) any clip, whenReady(f) runs f once it is built, ready.
const MOB_PX = new TH.BoxGeometry(.01,.01,.01);
let mobN = 0;
function mobG(id, o={}){
  const g = new TH.Group(), aim = new TH.Group(), flip = new TH.Group(), root = new TH.Group(), U = g.userData;
  flip.rotation.y = Math.PI; root.scale.setScalar((o.s || 1)/16); aim.position.y = o.y || 0;
  flip.add(root); aim.add(flip); g.add(aim);
  // an invisible stand-in mesh: callers that recolour or fade a model (own(), tint(), fade()) before or after it loads
  // reach the real materials through it (copied over each frame)
  const px = new TH.Mesh(MOB_PX, new TH.MeshLambertMaterial({color:0xffffff})); px.visible = false; g.add(px);
  if (o.seat) for (let i=0;i<5;i++){ const a = new TH.Object3D(); a.position.copy(o.seat); g.add(a); }
  const base = id.split('@')[0], ph = o.phase ?? (mobN++ * 2.37) % 9, waits = [];
  let M = null, last = null, mats = [];
  U.ready = false; U.aim = aim; U.clip = o.clip || 'idle'; U.mob = id;
  U.whenReady = f => M ? f(g) : waits.push(f);
  U.play = (clip, t) => {
    last = [clip, t]; if (!M) return;
    for (const n in M.bones){ const b = M.bones[n], r = M.rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.copy(r.s); }
    const a = M.D.anims.find(x => x.n === clip) || M.D.anims.find(x => x.n === U.clip); if (!a) return;
    const tm = a.loop === 'loop' ? ((t % a.len) + a.len) % a.len : Math.max(0, Math.min(t, a.len)), rad = TH.MathUtils.degToRad;
    for (const b of a.bones){
      const q = M.bones[b.n]; if (!q) continue;
      if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); q.rotation.x += rad(v[0]); q.rotation.y += rad(v[1]); q.rotation.z += rad(v[2]); }
      if (b.ch.position){ const v = mobSample(b.ch.position, tm); q.position.x += v[0]; q.position.y += v[1]; q.position.z += v[2]; }
      if (b.ch.scale){ const v = mobSample(b.ch.scale, tm), k = M.rest[b.n].s; q.scale.set(Math.max(v[0],1e-4)*k.x, Math.max(v[1],1e-4)*k.y, Math.max(v[2],1e-4)*k.z); }
    }
    if (U.after) U.after(M);
  };
  U.anim = t => U.play(U.clip, t + ph);
  mobLoad(base, D => {
    if (!D) return;
    M = mobBuild(D, id, root); M.D = D; U.bones = M.bones; U.rest = M.rest;
    root.traverse(m => { if (m.isMesh && !mats.includes(m.material)) mats.push(m.material); });
    // own copies, always on the transparent pass (alpha-tested, so opaque parts still write depth): fades just work
    mats = mats.map(m0 => { const m = m0.clone(); m.userData.t0 = m0.transparent; m.transparent = true; return m; });
    root.traverse(m => { if (m.isMesh) m.material = mats[m.material.transparent && m.material.depthWrite === false ? mats.findIndex(q => q.userData.t0) : mats.findIndex(q => !q.userData.t0)] || mats[0]; });
    if (o.built) o.built(M, g);
    U.ready = true; U.play(...(last || [U.clip, ph])); waits.splice(0).forEach(f => f(g));
    views.forEach(v => v.dirty = true);
  });
  const umw = g.updateMatrixWorld;
  g.updateMatrixWorld = function(force){
    if (M){ if (U.pre) U.pre(M); const p = px.material;
      for (const m of mats){ m.color.copy(p.color); m.opacity = p.opacity; m.depthWrite = !m.userData.t0 && p.depthWrite !== false && p.opacity > .98; } }
    umw.call(this, force);
  };
  return g;
}
// runs f once every creature inside obj has loaded (thumbnails and the bestiary frame the real model)
function mobsReady(obj, f){
  const w = []; obj.traverse(o => { if (o.userData.whenReady && !o.userData.ready) w.push(o); });
  let n = w.length; if (!n) return f(obj);
  w.forEach(o => o.userData.whenReady(() => { if (--n === 0) f(obj); }));
}
// the world box of what obj draws (instanced block grids counted block by block; hidden parts left out)
function objBox(obj){
  obj.updateMatrixWorld(true); const box = new TH.Box3(), b = new TH.Box3(), m = new TH.Matrix4();
  obj.traverseVisible(o => { if (!o.isMesh || !o.geometry) return; const g = o.geometry; if (!g.boundingBox) g.computeBoundingBox();
    if (o.isInstancedMesh) for (let i=0;i<o.count;i++){ o.getMatrixAt(i, m); box.union(b.copy(g.boundingBox).applyMatrix4(m.premultiply(o.matrixWorld))); }
    else box.union(b.copy(g.boundingBox).applyMatrix4(o.matrixWorld)); });
  return box;
}
// The First: plain, or now and then one of the six roles (each shows its own kit and skin), as a village mixes them.
const FIRST_MIX = [null, 'gatherer', null, 'mender', 'wayfinder', null, 'wellkeeper', 'mourner', null, 'elder'];
let firstN = 0;
function firstModel(role){
  const v = role === undefined ? FIRST_MIX[firstN++ % FIRST_MIX.length] : role;
  const g = mobG(v ? 'the-first@' + v : 'the-first', {clip:'idle'}), play = g.userData.anim;
  // callers turn it with userData.r0 (where it faces) and play anim(t) each frame
  g.userData.anim = t => { if (g.userData.r0 !== undefined) g.rotation.y = g.userData.r0; play(t); };
  return g;
}
// humanoid(): a plain figure of boxes, kept only for things with no model in the game or the mod (the lore's ward)
function humanoid(col, eye, o={}){
  const g = new TH.Group(), h = o.h||1, op = o.op;
  const mo = op ? {op} : undefined;
  const legs = [], arms = [];
  for (const sx of [-1,1]){
    legs.push(bx(g, sx*.2, 1.5*h, 0, .2, 3*h, .2, col, mo));
    const a = new TH.Group(); a.position.set(sx*.55, 4.6*h, 0); bx(a, 0, -1.6*h*(o.arm||1), 0, .17, 3.2*h*(o.arm||1), .17, col, mo); g.add(a); arms.push(a);
  }
  bx(g, 0, 3.85*h, 0, .8, 1.7*h, .42, o.body||col, mo);
  const head = bx(g, 0, 4.95*h, 0, o.headW||.75, .6, .62, col, mo);
  for (const sx of [-1,1]) bx(g, sx*.18, 4.97*h, .32, .17, .08, .02, eye, {glow:1});
  if (o.stripe) for (const y of [3.4,4.1]) bx(g, 0, y*h, .22, .82, .06, .02, o.stripe, {glow:1});
  g.userData.parts = {legs, arms, head};
  return g;
}
const hollowModel = () => mobG('hollow', {clip:'drift'});
// endermanModel(skin, eyes, o): the scenes name the kind by its old colours. A vanilla Enderman; the Aberrant (teal
// seams, or the red-eyed one laid to rest) is the vanilla model in the mod's aberrant_enderman skin with its own
// restless idle (AberrantModel); the Peeled has its own mod model; the green one in the gate scenes is a Zombie.
function endermanModel(col='', eye='', o={}){
  const c = String(col).toLowerCase(), e = String(eye).toLowerCase();
  if (c === '#3f7a3f') return mobG('zombie', {clip:'walk'});
  if (c === '#6e6a76' || c === '#3a3044') return mobG('peeled', {clip:'idle'});
  if (o.stripe || e === '#ff4a6a' || e === '#ff3a5a') return mobG('enderman@aberrant', {clip:'idle_aberrant'});
  return mobG('enderman', {clip:'idle'});
}
const drifterModel = () => mobG('void-drifter', {clip:'drift'});
// Breath Grazers: mostly violet, about one in seven pale lavender, a rare rose-gold (EndOverhaulConfig grazer shares)
let grazerN = 0;
function grazerModel(v){
  const k = grazerN++, vr = v !== undefined ? v : k % 7 === 3 ? 'lavender' : k % 11 === 6 ? 'rose_gold' : null;
  return mobG(vr ? 'breath-grazer@' + vr : 'breath-grazer', {clip:'drift'});
}
// a Wyrm; the old long pale one with whiskers and a saddle is the Elder Wyrm. Children 2..6 mark the seat.
const wyrmModel = (o={}) => (o.whiskers || (o.n || 10) > 12) ? mobG('elder-wyrm', {clip:'hover', seat:V3(0,1.3,0)}) : mobG('wyrm', {clip:'swim', seat:V3(0,1.1,0)});
const shadowModel = () => mobG('wyrm-shadow', {clip:'glide'});
const shelllessModel = () => mobG('shellless-shulker', {clip:'idle'});
// The dragons: the Eyrie (cluster) dragon by default; the old wild colours give a Wild Dragon, the pale ones a Young one.
function dragonModel(o={}){
  const k = String(o.K || '').toLowerCase();
  const id = k === '#7d705f' ? 'wild-dragon' : k === '#b9b2a4' ? 'wild-dragon@young' : 'cluster-dragon';
  return mobG(id, {clip:'fly', s:2/3});
}
const keeperModel = () => mobG('threshold-keeper', {clip:'idle'});
const crawlerModel = () => mobG('chorus-crawler', {clip:'idle'});
const brewerModel = () => mobG('end-brewer', {clip:'idle'});
// a Void Mote drawn at its renderer's 2.4x, floating
const moteModel = () => mobG('void-mote', {clip:'drift', s:2.4, y:.6});
const mitesModel = () => mobG('endermite', {clip:'idle'});
const scutterModel = () => mobG('scutter', {clip:'idle'});
const mothModel = () => mobG('chorus-moth', {clip:'fly'});
const shardmoleModel = () => mobG('shardmole', {clip:'idle'});
const chainboundModel = () => mobG('chainbound-crawler', {clip:'idle'});
const shellwardModel = () => mobG('shellward', {clip:'idle'});
const seamCrawlerModel = () => mobG('seam-crawler', {clip:'idle'});
const puffwispModel = () => mobG('puffwisp', {clip:'idle'});
const custodianModel = () => mobG('custodian', {clip:'idle'});
const ingestorModel = () => mobG('ingestor', {clip:'idle'});
// The Vaulter. userData.pose(f): f 0 lying flat .. 1 arched to leap (its charge clip, held at that point).
// Children 2..6 mark the saddle (lore scenes seat a rider on children[5]).
function vaulterModel(){
  const g = mobG('vaulter', {clip:'idle', seat:V3(0,1.05,0)});
  // the charge clip holds the full arch: blend from the rest pose toward it by f
  let lastF;
  g.userData.whenReady(() => { if (lastF !== undefined) g.userData.pose(lastF); });
  g.userData.pose = f => { const U = g.userData; lastF = f; U.play('charge', .3); if (!U.ready) return; const k = Math.max(0, Math.min(1, f));
    for (const n in U.bones){ const b = U.bones[n], r = U.rest[n]; b.rotation.set(r.r.x + (b.rotation.x - r.r.x)*k, r.r.y + (b.rotation.y - r.r.y)*k, r.r.z + (b.rotation.z - r.r.z)*k);
      b.position.lerpVectors(r.p, b.position, k); b.scale.lerpVectors(r.s, b.scale, k); } };
  return g;
}
// Tear Frogs: violet, teal or pale. userData.tongue is moved as before (scale.z stretches it, a link is .1 long);
// the frog's own tongue bone follows it.
function tearFrogModel(col='#7a4fd0'){
  const c = String(col).toLowerCase(), v = c === '#2fa38f' || c === '#3fd0b0' ? 'teal' : c === '#a8a6bc' || c === '#e6e6f2' ? 'pale' : null;
  const tg = new TH.Object3D(); tg.position.z = .7;
  const g = mobG(v ? 'tear-frog@' + v : 'tear-frog', {clip:'idle'}); g.userData.tongue = tg;
  let len = 1;
  g.userData.whenReady(() => { const e = g.userData.bones && window.MOBD['tear-frog'].els.find(x => x.b === 'tongue'); if (e) len = Math.max(.5, Math.abs(e.t[2] - e.f[2])); });
  g.userData.after = M => { const b = M.bones.tongue; if (!b || tg.scale.z <= 1.01) return; b.scale.z = M.rest.tongue.s.z*tg.scale.z*1.6/len; };
  return g;
}
// a Tear Cube; sz is its size (the renderer draws the model at that scale)
const tearCubeModel = (sz=1) => mobG('tear-cube', {clip:'idle', s:sz*2});
// A Shulker (vanilla, purple; cracked: the mod's crack layer). userData.lid moves as before: lid.position.y .7 shut,
// higher open; the lid bone follows it.
function shulkerModel(o={}){
  const lid = new TH.Object3D(); lid.position.y = .7;
  const g = mobG(o.cracked ? 'shulker@cracked' : 'shulker', {clip:'idle'}); g.userData.lid = lid;
  let moved = false;
  g.userData.pre = M => { if (lid.position.y !== .7) moved = true; if (moved && M.bones.lid) M.bones.lid.position.y = M.rest.lid.p.y + (lid.position.y - .7)*16; };
  g.userData.after = M => { if (moved && M.bones.lid) M.bones.lid.position.y = M.rest.lid.p.y + (lid.position.y - .7)*16; };
  return g;
}
// The Onlooker: userData.eye turns the whole eye to look (eye.lookAt(p)).
function onlookerModel(){ const g = mobG('onlooker', {clip:'idle'}); g.userData.eye = g.userData.aim; return g; }
// The Lith, its Grove dress by default
const lithModel = (v) => mobG(v ? 'lith@' + v : 'lith', {clip:'breathe'});
// A Caged End Brewer: the Brewer in the mod's Brewer Cage block
function cagedBrewer(){
  const g = new TH.Group(), b = mobG('end-brewer', {clip:'idle', s:.55}); g.add(b);
  blk(g, 'brewer_cage', 0, .5, 0);
  g.userData.anim = b.userData.anim; return g;
}
// The Threshold's Chain Post: the real block, with its four chains rising from the corner bosses like an open claw
// (ChainPostPose: 5 links of .25, leaning out 14 degrees and 5.5 more each link, swaying) and the heart crystal.
function postModel(){
  const g = new TH.Group(); blk(g, 'chain_post', 0, .5, 0);
  const tex = btex('v:chain'), mat = new TH.MeshLambertMaterial({map:tex, alphaTest:.5, side:TH.DoubleSide});
  const seg = new TH.BufferGeometry(), P = [], UV = [], I = [];
  // two crossed planes 4 px wide, .25 tall, the chain texture's left strip (3 px of 16)
  [[1,0],[0,1]].forEach(([a,b],k) => { const o = k*4; P.push(-.125*a,0,-.125*b, .125*a,0,.125*b, .125*a,.25,.125*b, -.125*a,.25,-.125*b);
    const u0 = k ? 3/16 : 0, u1 = k ? 6/16 : 3/16; UV.push(u0,0, u1,0, u1,.25, u0,.25); I.push(o,o+1,o+2, o,o+2,o+3); });
  seg.setAttribute('position', new TH.Float32BufferAttribute(P,3)); seg.setAttribute('uv', new TH.Float32BufferAttribute(UV,2)); seg.setIndex(I); seg.computeVertexNormals();
  const chains = [];
  for (let c=0;c<4;c++){ const sx = c&1 ? 1 : -1, sz = c&2 ? 1 : -1; let par = new TH.Group(); par.position.set(sx*4.5/16, 12.5/16, sz*4.5/16); g.add(par);
    const links = []; for (let i=0;i<5;i++){ const l = new TH.Group(); if (i) l.position.y = .25; l.add(new TH.Mesh(seg, mat)); par.add(l); links.push(l); par = l; }
    chains.push([links, sx, sz, c*1.7]); }
  const heart = new TH.Group(); heart.position.y = 14.6/16; bx(heart, 0, 0, 0, .2, .2, .2, '#c58cff', {glow:1}); g.add(heart);
  g.userData.anim = t => { chains.forEach(([ls, sx, sz, cp]) => ls.forEach((l,i) => { const k = i/4, sw = .07*(.4 + .6*k)*Math.sin(2*Math.PI/5.3*t + cp - .55*i);
      const p = (i ? 5.5 : 14)*Math.PI/180 + sw, y = .08*Math.sin(2*Math.PI/3.7*t + cp*1.3 - .5*i);
      l.rotation.set(0,0,0); l.rotateOnAxis(V3(sz,0,-sx).normalize(), p); l.rotateOnAxis(V3(0,1,0), y); }));
    heart.rotation.set(.6, t*.6, .78); heart.position.y = 14.6/16 + Math.sin(t*1.3)*.03; heart.scale.setScalar(1 + .12*Math.max(0, Math.sin(t*3))); };
  g.userData.anim(0);
  return g;
}
// A Dimensional Tear: three tear blocks standing a block above the ground (DimensionalTearFeature), with portal motes.
function tearModel(){
  const g = new TH.Group(), ms = [1.5,2.5,3.5].map(y => blk(g, 'dimensional_tear', 0, y, 0, {ry:Math.PI/2}));
  const fx = pfx(g, 'portal', {n:18, r:1.1, size:.16, seed:9}); fx.position.y = 2.5; fx.scale.set(.4,1.6,1);
  g.userData.anim = t => { fx.rotation.y = t*.3; fx.userData.parts.forEach((p,i) => { p.position.y = ((p.userData.v.y + t*.25 + i*.13) % 1.1) - .55; }); };
  return g;
}
// A First's Void Well: the rim of end stone bricks (cracked, mossy, plain end stone), void well blocks inside, the Well
// Heart in the middle, as FirstWellPiece lays it (the heart beats).
function wellHeartModel(){
  const g = new TH.Group(), vb = new VB();
  for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){
    if (Math.max(Math.abs(x),Math.abs(z)) === 2){ const r = hn(x,z,7); vb.add(x,0,z, r < .18 ? C.es : r < .45 ? 'cracked_end_stone_bricks' : r < .6 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); }
    else if (x || z) vb.add(x,0,z,'void_well');
    vb.add(x,-1,z,C.es);
  }
  const s = .7; vb.build(g, s);
  const h = blk(g, 'well_heart', 0, 0, 0, {s});
  g.userData.anim = t => { h.scale.setScalar(s*(1 + Math.max(0, Math.sin(t*2))*.06)); };
  return g;
}
// Domain coral on an end stone bed with a chorus plant: the mod's coral block, coral and fans (bleached ones among them).
function coralModel(){
  const g = new TH.Group(), vb = new VB();
  for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) vb.add(x,0,z,C.es);
  [[0,1,0],[1,1,0],[-1,1,-1]].forEach(([x,y,z]) => vb.add(x,y,z,'domain_coral_block'));
  vb.build(g,.5);
  [[0,2,0,'domain_coral'],[1,2,0,'domain_coral_fan'],[-1,2,-1,'bleached_domain_coral'],[-1,1,1,'domain_coral'],[1,1,-1,'domain_coral_fan'],[0,1,-2,'bleached_domain_coral']]
    .forEach(([x,y,z,b]) => blk(g, b, x*.5, y*.5, z*.5, {s:.5}));
  chorusPlant(g, 1.2, .25, 1.2, .25);
  return g;
}
function chorusPlant(g, x, y, z, s=1, type){
  // a wild chorus plant from the real blocks, grown the vanilla way on a short stem; the same place always grows the same plant
  const cv = new CVB(type), r = rng(Math.abs(Math.round(x*31 + z*17 + y*7)) + 5);
  cv.add(0,1,0); cv.add(0,2,0); chorusGrow(cv, 0, 3, 0, r, 4);
  const h = new TH.Group(), k = new TH.Group(); h.position.set(x,y,z); k.scale.setScalar(s); k.position.y = -.5*s; h.add(k); cv.build(k); g.add(h); return h;
}
// The player: the vanilla player model (wide arms) in a real skin: Steve for the default, else one of the other default
// skins picked by the old shirt colour so different players still look different. Built at once (creatures/vanilla.js
// loads up front). children: [0] right leg, [1] left leg, [2] body, [3] head, [4] hat layer, [5] right arm, [6] left
// arm, each a mesh turning on its joint; userData.walk(t, on) swings legs and arms.
const PSKINS = ['alex','ari','efe','kai','makena','noor','sunny','zuri'], PTEX = {};
function skinTex(n){
  if (PTEX[n]) return PTEX[n];
  const t = new TH.TextureLoader().load(`creatures/${n}.png`, () => views.forEach(v => v.dirty = true));
  t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return PTEX[n] = t;
}
const PGEO = {};
function mobPartGeo(D, e, pv){
  const i = e.i || 0, s = [0,1,2].map(k => Math.max(e.t[k] - e.f[k] + i*2, .001));
  const geo = new TH.BoxGeometry(s[0], s[1], s[2]), uv = geo.attributes.uv;
  e.u.forEach((f,n) => { if (!f){ const p = geo.attributes.position; for (let k=0;k<4;k++) p.setXYZ(n*4+k, 0, 0, 0); return; } const u1 = f[0]/D.tw, v1 = 1 - f[1]/D.th, u2 = f[2]/D.tw, v2 = 1 - f[3]/D.th;
    uv.setXY(n*4, u1, v1); uv.setXY(n*4+1, u2, v1); uv.setXY(n*4+2, u1, v2); uv.setXY(n*4+3, u2, v2); });
  geo.translate((e.f[0]+e.t[0])/2 - pv[0], (e.f[1]+e.t[1])/2 - pv[1], (e.f[2]+e.t[2])/2 - pv[2]);
  geo.rotateY(Math.PI); geo.scale(1/16, 1/16, 1/16); return geo;
}
function person(shirt='#3d7fd0'){
  // the grey-blue figures of the stronghold camps are Pillagers (StrongholdCampPiece spawns them): the illager model
  const s = String(shirt).toLowerCase(), pil = s === '#5a6470' || s === '#3a3a40', D = window.MOBD[pil ? 'pillager' : 'player'];
  let h = 0; for (const ch of s) h = (h*31 + ch.charCodeAt(0)) >>> 0;
  const skin = pil ? 'pillager' : s === '#3d7fd0' ? 'player' : 'player-' + PSKINS[h % PSKINS.length];
  const mat = new TH.MeshLambertMaterial({map:skinTex(skin), alphaTest:.5, side:TH.DoubleSide});
  const g = new TH.Group(), parts = {};
  for (const n of ['right_leg','left_leg','body','head','hat','right_arm','left_arm']){
    const b = D.bones.find(x => x.n === n), els = D.els.filter(e => e.b === n);
    const gk = (pil ? 'pillager:' : '') + n, geos = PGEO[gk] || (PGEO[gk] = els.map(e => mobPartGeo(D, e, b.o)));
    const m = new TH.Mesh(geos[0] || MOB_PX, mat); if (!geos[0]) m.visible = false;
    geos.slice(1).forEach(q => m.add(new TH.Mesh(q, mat)));
    m.position.set(-b.o[0]/16, b.o[1]/16, -b.o[2]/16); g.add(m); parts[n] = m;
  }
  const {right_leg:rl, left_leg:ll, right_arm:ra, left_arm:la} = parts;
  g.userData.walk = (t, on) => { const a = on ? Math.sin(t*9) : 0; rl.rotation.x = a*.8; ll.rotation.x = -a*.8; ra.rotation.x = -a*.6; la.rotation.x = a*.6; };
  g.userData.parts = parts;
  return g;
}
// A player gliding on an Elytra, head first along +z (the vanilla elytra model and texture)
function glider(){
  const g = new TH.Group(), p = person(); p.rotation.x = Math.PI/2; p.position.set(0, -.1, -.9); g.add(p);
  const el = mobG('elytra', {clip:'glide'}); p.add(el);
  g.userData.anim = t => el.userData.anim(t); el.userData.anim(0);
  return g;
}
// A cat (vanilla, the all-black one); it sits and flicks its tail
function catModel(){ const g = mobG('cat', {clip:'idle', s:.8}); return g; }
const BEASTS = {
  first:['The First', () => firstModel(null)], hollow:['The Hollow', hollowModel], mote:['Void Mote', moteModel], brewer:['End Brewer', brewerModel],
  drifter:['Void Drifter', drifterModel], crawler:['Chorus Crawler', crawlerModel],
  peeled:['The Peeled', () => endermanModel('#6e6a76','#e8e2ff',{h:.85})], aberrant:['Aberrant Enderman', () => endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'})],
  endermite:['Endermite', mitesModel], grazer:['Breath Grazer', () => grazerModel(null)], wyrm:['Wyrm', wyrmModel], shadow:['Wyrm Shadow', shadowModel],
  elderwyrm:['Elder Wyrm', () => wyrmModel({whiskers:1})],
  shellless:['Shellless Shulker', shelllessModel], dragon:['Eyrie Dragon', () => mobG('cluster-dragon', {clip:'perch_idle', s:2/3})],
  wild:['Wild Dragon', () => { const g = mobG('wild-dragon', {clip:'perch_idle'}); g.scale.setScalar(.6); return g; }],
  young:['Young Dragon', () => { const g = mobG('wild-dragon@young', {clip:'perch_idle'}); g.scale.setScalar(.25); return g; }], keeper:['Threshold Keeper', keeperModel], shellward:['Shellward', shellwardModel], chainbound:['Chainbound Crawler', chainboundModel],
  scutter:['Scutter', scutterModel], moth:['Chorus Moth', mothModel], shardmole:['Shardmole', shardmoleModel],
  post:['Chain Post', postModel], tear:['Dimensional Tear', tearModel], wellheart:['Well Heart', wellHeartModel], coral:['Coral and Chorus', coralModel],
  tearfrog:['Tear Frog', () => tearFrogModel()], tearcube:['Tear Cube', () => tearCubeModel(1)], crawlerseam:['Seam Crawler', seamCrawlerModel], vaulter:['Vaulter', vaulterModel], puffwisp:['Puffwisp', puffwispModel], custodian:['The Custodian', custodianModel], onlooker:['The Onlooker', onlookerModel], lith:['The Lith', () => lithModel()], cagedbrewer:['Caged End Brewer', cagedBrewer], ingestor:['The Ingestor', ingestorModel]
};
function itemModel(name, s=.12){
  const px = window.ICONPIX(name), g = new TH.Group(), vb = new VB();
  for (const [x,y,c] of px) vb.add(x-7.5, 7.5-y, 0, c);
  vb.build(g, s); return g;
}

// ---------- scenes ----------
const SC = {};
SC.domain = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#120a20', 80, 190); lights(s); atmos(s,{R:50, y0:-8, h:30, seed:2});
  const vb = new VB(), pil = [], posts = [], mobs = [];
  island(vb,0,0,0,10,(x,z,n,d)=> { if (d >= 2 && n > .93) plant(vb,x,1,z,n); return d<2 ? 'bedrock' : C.es; },1);
  for (let i=0;i<6;i++){
    const a = i/6*Math.PI*2, px = Math.round(Math.cos(a)*6.5), pz = Math.round(Math.sin(a)*6.5), h = 6 + (i%3)*2;
    for (let y=1;y<=h;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) vb.add(px+dx,y,pz+dz,C.obs);
    pil.push(V3(px+.5,h+1.6,pz+.5));
  }
  for (let y=1;y<=2;y++) vb.add(0,y,0,'bedrock');
  const sats = [];
  for (let i=0;i<6;i++){
    const a = i/6*Math.PI*2+.3, R = 30, x = Math.round(Math.cos(a)*R), z = Math.round(Math.sin(a)*R), y = -2 + (i%2)*2;
    island(vb,x,y,z,4.2,C.es,10+i); sats.push(V3(x,y,z));
    for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) if (dx||dz) vb.add(x+dx,y+1,z+dz,C.pur);
    for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) vb.add(x+dx,y+2,z+dz,C.pur2);
    const p = V3(x+3,y+1,z-1); vb.add(p.x,p.y,p.z,'chain_post'); posts.push(p);
  }
  for (const [x,z] of [[-7,3],[5,-8],[8,6]]){ vb.add(x,1,z,'chain_post'); posts.push(V3(x,1,z)); }
  vb.build(s);
  const cry = pil.map(p => { const m = bx(s,p.x,p.y,p.z,.9,.9,.9,'#ff7ad9',{glow:1}); const c = bx(s,p.x,p.y,p.z,1.3,1.3,1.3,'#ffd0f4',{op:.25,glow:1}); return [m,c]; });
  const clouds = cloudBoxes(s, 110, 44, 13, '#c9a3e0', .13, 3, 6);
  s.add(new TH.Mesh(new TH.SphereGeometry(48,28,12,0,Math.PI*2,0,Math.PI/2), new TH.MeshBasicMaterial({color:'#9b6bff', wireframe:true, transparent:true, opacity:.06})));
  const dr = dragonModel(); dr.scale.setScalar(.9); s.add(dr);
  sats.forEach((p,i) => { chorusPlant(s, p.x-2, p.y+.5, p.z+2, .6); if (i%2) { const e = endermanModel('#120e18','#c58cff'); e.position.set(p.x+1.5, p.y+.5, p.z+2); e.scale.setScalar(.6); s.add(e); mobs.push(e); } });
  const gzs = [0,1,2].map(i => { const g = grazerModel(); g.scale.setScalar(.9); s.add(g); mobs.push(g); return g; });
  const wy = wyrmModel(); s.add(wy); mobs.push(wy);
  const lg = new TH.BufferGeometry(); lg.setAttribute('position', new TH.Float32BufferAttribute(new Array(24).fill(0),3));
  const bolt = new TH.Line(lg, new TH.LineBasicMaterial({color:'#f2e6ff'})); bolt.visible = false; s.add(bolt);
  const g1 = glider(), g2 = glider(); s.add(g1); s.add(g2);
  const cg = new TH.BufferGeometry(); cg.setAttribute('position', new TH.Float32BufferAttribute([0,0,0,0,0,0],3));
  const chain = new TH.Line(cg, new TH.LineBasicMaterial({color:'#c9c9d6'})); s.add(chain);
  const P = posts[0], S0 = V3(P.x+22, 8, P.z+14), lab = {t:'Grounded', p:V3(), hide:true};
  let flash = 0;
  return {scene:s, cam:{target:V3(0,3,0), dist:78, el:.42, az:.9, min:25, max:150},
    labels:[{t:'The Eyrie', p:V3(0,12,0)},{t:'Breath cloud layer', p:V3(-26,14,22)},{t:'Satellite island', p:sats[2].clone().add(V3(0,5,0))},{t:'Chain Post', p:P.clone().add(V3(0,4,0))},{t:'Domain edge', p:V3(34,34,0)},{t:'Above the clouds: free', p:V3()},lab],
    update(t,dt,L){
      mobs.forEach(m => m.userData.anim && m.userData.anim(t));
      gzs.forEach((g,i) => { const b = t*.12 + i*2.1; g.position.set(Math.cos(b)*8, 9 + Math.sin(t*.7+i)*.6, Math.sin(b)*8); g.rotation.y = -b; });
      { const b = -t*.3; wy.position.set(Math.cos(b)*18, 11, Math.sin(b)*18); wy.lookAt(Math.cos(b-.2)*18, 11, Math.sin(b-.2)*18); }
      const a = t*.25; dr.position.set(Math.cos(a)*13, 8+Math.sin(t*.7)*1.5, Math.sin(a)*13); dr.lookAt(Math.cos(a+.2)*13, 8, Math.sin(a+.2)*13); dr.userData.anim(t);
      cry.forEach(([m,c],i) => { m.rotation.set(t+i, t*1.3, 0); c.rotation.set(-t, t*.7+i, 0); });
      clouds.forEach(c => { c.position.x += c.userData.v*dt; });
      flash -= dt; if (flash < -1.2 - Math.random()*2){ const p = pil[(Math.random()*pil.length)|0], arr = lg.attributes.position.array; for (let i=0;i<8;i++){ arr[i*3] = p.x + (i&&i<7?(Math.random()-.5)*2.5:0); arr[i*3+1] = 30 - i*(30-p.y)/7; arr[i*3+2] = p.z + (i&&i<7?(Math.random()-.5)*2.5:0); } lg.attributes.position.needsUpdate = true; flash = .14; }
      bolt.visible = flash > 0;
      const u = (t % 9)/9, top = P.clone().add(V3(0,7,0));
      if (u < .55){ g1.position.lerpVectors(S0, top, u/.55); chain.visible = false; lab.hide = true; }
      else { const k = (u-.55)/.45, e = 1-(1-k)**3; g1.position.lerpVectors(top, P.clone().add(V3(0,3.4,0)), e); chain.visible = true; const ar = cg.attributes.position.array; ar[0]=P.x; ar[1]=P.y+.4; ar[2]=P.z; ar[3]=g1.position.x; ar[4]=g1.position.y; ar[5]=g1.position.z; cg.attributes.position.needsUpdate = true; lab.hide = false; lab.p.copy(g1.position).add(V3(0,1.5,0)); }
      g1.lookAt(top.x - 6, g1.position.y, top.z - 4);
      const b = t*.18; g2.position.set(Math.cos(b)*32, 18, Math.sin(b)*32); g2.lookAt(Math.cos(b+.1)*32, 18, Math.sin(b+.1)*32);
      L[5].p.copy(g2.position).add(V3(0,1.5,0));
    }};
};
SC.scale = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0d0a16'); lights(s,.8,.7);
  const vb = new VB();
  for (let x=-32;x<32;x++) for (let z=-32;z<32;z++) vb.add(x,0,z, (Math.floor(x/8)+Math.floor(z/8))%2 ? C.es : C.es2);
  for (let x=-4;x<4;x++) for (let z=-4;z<4;z++){ vb.add(x,16,z,C.grass); }
  vb.build(s);
  bx(s,-.5,26,-.5,1,1,1,'netherrack');
  const lm = new TH.LineBasicMaterial({color:'#b9a8ff', transparent:true, opacity:.55}), pts = [];
  const cor = (h,y) => [[-h,-h],[h,-h],[h,h],[-h,h]].map(([x,z]) => V3(x-.5,y,z-.5));
  const A = cor(.5,25.5), B1 = cor(4,16.5), B0 = cor(4,15.5), Cc = cor(32,.5);
  for (let i=0;i<4;i++){ pts.push(A[i],B1[i],B0[i],Cc[i]); }
  s.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(pts), lm));
  const beam = bx(s,-.5,13,-.5,.25,26,.25,'#3fd0b0',{glow:1,op:.7});
  const pl = new TH.Group(); bx(pl,0,1.4,0,.5,.8,.3,'#3d7fd0'); bx(pl,0,.5,0,.5,1,.3,'#4a3a6a'); bx(pl,0,2.05,0,.5,.5,.5,'#c9a27a'); pl.position.set(2,16.5,2);
  const pl2 = pl.clone(); pl2.position.set(10,.5,6); s.add(pl,pl2);
  return {scene:s, cam:{target:V3(0,10,0), dist:82, el:.5, az:.75, min:20, max:160},
    labels:[{t:'Nether · 1 block', p:V3(0,28,0)},{t:'Overworld · 8 × 8 blocks', p:V3(4,18,-4)},{t:'End · 64 × 64 blocks', p:V3(28,2,-28)},{t:'Same position, scaled', p:V3(0,8,0)}],
    update(t){ beam.material.opacity = .45 + Math.sin(t*3)*.25; }};
};
SC.cluster = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#9fc4e8'); s.fog = new TH.Fog('#9fc4e8', 80, 160); lights(s,.7,.9);
  const vb = new VB(), R = 34, sats = [];
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const d = Math.hypot(x,z); if (d > R - hn(x,z,2)*2) continue; vb.add(x,0,z, hn(x,z,5)>.97?'moss_block':C.grass); vb.add(x,-1,z,C.dirt); vb.add(x,-2,z,C.dirt); }
  for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===4){ for (let y=1;y<=(hn(x,z,9)>.4?2:1);y++) vb.add(x,y,z, hn(x,y,z)>.5?C.brick:C.brick2); } else vb.add(x,0,z,C.brick2); }
  for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 && Math.abs(x)!==Math.abs(z)) vb.add(x,1,z,C.frame); else if (e<2) vb.add(x,.6,z,'#1c0f3a',{glow:1}); }
  const r = rng(11);
  for (let i=0;i<6;i++){
    const a = i/6*Math.PI*2 + (r()-.5)*.4, d = 19 + r()*7, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); sats.push(V3(x,0,z));
    for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ vb.add(x+dx,1,z+dz, hn(x+dx,z+dz,3) > .7 ? 'mossy_stone_bricks' : hn(x+dx,z+dz,3) > .45 ? 'cracked_stone_bricks' : 'stone_bricks'); const e = Math.max(Math.abs(dx),Math.abs(dz)); if (e===2 && (Math.abs(dx)===2&&Math.abs(dz)===2)) { vb.add(x+dx,2,z+dz,C.es); vb.add(x+dx,3,z+dz,C.es); vb.add(x+dx,4,z+dz,C.pur); } }
    vb.add(x,2,z,C.frame); vb.add(x+1,2,z,C.frame); vb.add(x,2,z+1,C.frame); vb.add(x+1,2,z+1,C.frame);
  }
  for (let i=0;i<12;i++){ const a = r()*Math.PI*2, d = 8 + r()*24, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); if (sats.some(p => Math.hypot(p.x-x,p.z-z)<4)) continue; for (let y=1;y<=3;y++) vb.add(x,y,z,'oak_log'); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) for (let y=4;y<=5;y++) vb.add(x+dx,y,z+dz,'azalea_leaves'); vb.add(x,6,z,'azalea_leaves'); }
  vb.build(s);
  const lines = new TH.LineSegments(new TH.BufferGeometry().setFromPoints(sats.flatMap(p => [V3(0,1.6,0), V3(p.x,1.6,p.z)])), new TH.LineDashedMaterial({color:'#ffffff', dashSize:1, gapSize:.8, transparent:true, opacity:.75}));
  lines.computeLineDistances(); s.add(lines);
  const start = V3(-6,1,30), near = sats.reduce((a,b) => a.distanceTo(start) < b.distanceTo(start) ? a : b);
  const pl = new TH.Group(); bx(pl,0,1.4,0,.5,.8,.3,'#3d7fd0'); bx(pl,0,.5,0,.5,1,.3,'#4a3a6a'); bx(pl,0,2.05,0,.5,.5,.5,'#c9a27a'); pl.position.copy(start); s.add(pl);
  const eye = itemModel('eye',.045), trail = []; s.add(eye);
  for (let i=0;i<10;i++) trail.push(spark(s,'portal','#d9a8ff',.45));
  const end = V3(near.x,3,near.z), mid = start.clone().lerp(end,.5).add(V3(0,9,0)), crv = new TH.QuadraticBezierCurve3(start.clone().add(V3(0,2,0)), mid, end);
  return {scene:s, cam:{target:V3(0,0,4), dist:66, el:.72, az:.35, min:25, max:130},
    labels:[{t:'Main stronghold', p:V3(0,4,0)},{t:'Satellite: Threshold Stronghold', p:sats[(sats.indexOf(near)+3)%6].clone().add(V3(0,6,0))},{t:'Eye flies to the nearest satellite', p:mid.clone()},{t:'250–750 blocks', p:sats[(sats.indexOf(near)+2)%6].clone().multiplyScalar(.5).add(V3(0,2.5,0))}],
    update(t){ const u = (t % 5)/5; eye.position.copy(crv.getPoint(Math.min(1,u*1.1))); eye.rotation.set(t*2,t*3,0); trail.forEach((m,i) => { m.position.copy(crv.getPoint(Math.max(0, Math.min(1,u*1.1) - (i+1)*.025))); m.visible = u*1.1 - (i+1)*.025 > 0; }); }};
};
SC.roost = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#140a22', 60, 130); lights(s); atmos(s,{R:22, y0:0, h:22, seed:6, col:'#ff9ae6'});
  REG = []; TAG = 'eco';
  const vb = new VB(), r = rng(21);
  island(vb,0,0,0,12,C.es,4);
  for (let i=0;i<70;i++){ const a = r()*Math.PI*2, d = Math.sqrt(r())*11, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); const fan = r() > .4; if (r()>.85){ vb.add(x,1,z,'domain_coral_block'); vb.add(x,2,z, fan ? 'domain_coral' : 'domain_coral_fan'); } else vb.add(x,1,z, fan ? 'domain_coral' : 'domain_coral_fan'); }
  for (let i=0;i<6;i++) for (let y=1;y<=7;y++){ vb.add(-9,y,-3+i%2,C.obs); }
  vb.build(s);
  const coral = REG.slice(); REG = [];
  [[5,1,4],[-4,1,6],[3,1,-7],[-6,1,-5]].forEach(p => chorusPlant(s,p[0],p[1]-.5,p[2],1));
  REG = [];
  const gr = [0,1,2,3].map(i => { const m = grazerModel(); m.userData.home = V3(Math.cos(i*1.6)*7, 6+i%2*2.5, Math.sin(i*1.6)*7); s.add(m); return m; });
  const gm = REG.slice(); REG = [];
  const wy = [0,1].map(i => { const m = wyrmModel(); m.userData.i = i; s.add(m); return m; });
  const wm = REG.slice(); REG = [];
  const clouds = cloudBoxes(s, 60, 16, 11, '#d78fcf', .22, 8);
  const cm = REG.slice(); REG = null; TAG = '';
  const dr = dragonModel(); dr.scale.setScalar(.8); s.add(dr);
  const cry = bx(s,-8.5,8.6,-2.5,.8,.8,.8,'#ff7ad9',{glow:1});
  let k = 0, goal = 0;
  const bleach = new TH.Color('#d6d4c8'), grey = new TH.Color('#77737e'), ash = new TH.Color('#4a4650'), tmp = new TH.Color();
  const lab = {t:'Domain active', p:V3(0,19,0)};
  const set = (ms, to, f) => ms.forEach(m => m.color.copy(m.userData.base).lerp(to, f));
  return {scene:s, cam:{target:V3(0,5,0), dist:50, el:.32, az:.6, min:14, max:100},
    labels:[lab,{t:'Breath Grazer', p:gr[0].position},{t:'Wyrm', p:V3()},{t:'Domain Coral', p:V3(2,2.5,2)},{t:'Stabilised Chorus', p:V3(5,8,4)}],
    act(a){ goal = a === 'kill' ? 1 : 0; },
    update(t,dt,L){
      k += Math.sign(goal-k) * Math.min(Math.abs(goal-k), dt/3);
      set(coral, bleach, k); set(gm, grey, k); set(wm, grey, k); set(cm, ash, k);
      gr.forEach((g,i) => { const h = g.userData.home; g.position.set(h.x + Math.sin(t*.3+i)*1.5 + Math.sin(t*40)*.06*k, h.y + Math.sin(t*.8+i)*.4 - k*3.5, h.z + Math.cos(t*.3+i)*1.5); g.rotation.y = t*.15+i; g.userData.anim(t*(1-k*.7)); });
      wy.forEach((w,i) => { const a = t*.35*(i?1:-1) + i*2; w.position.set(Math.cos(a)*9, 9+i*3 - k*k*12, Math.sin(a)*9); w.lookAt(Math.cos(a+.2*(i?1:-1))*9, w.position.y, Math.sin(a+.2*(i?1:-1))*9); w.userData.anim(t*(1-k*.8)); });
      L[2].p.copy(wy[0].position).add(V3(0,1.5,0));
      clouds.forEach(c => c.position.x += c.userData.v*dt*(1-k));
      dr.visible = k < .5; const a = t*.4; dr.position.set(Math.cos(a)*11, 16, Math.sin(a)*11); dr.lookAt(Math.cos(a+.2)*11, 16, Math.sin(a+.2)*11); dr.userData.anim(t);
      cry.visible = k < .5; cry.rotation.set(t, t*1.3, 0);
      lab.t = k < .02 ? 'Domain active' : k > .98 ? 'Domain cleared · Destabilised' : goal ? 'The dragon falls…' : 'Recovering…';
    }};
};
SC.portal = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#120c1c'); lights(s,.8,.8);
  const fm = new TH.MeshLambertMaterial({color:'#a77ba7', map:ntex(.2)}), px = .25, vb = new VB(), g = new TH.Group();
  const geo = new TH.BoxGeometry(px,px,px), Mx = new TH.Matrix4(), fr = [];
  for (let x=0;x<16;x++) for (let y=0;y<16;y++) for (let z=0;z<4;z++){ const e = Math.min(x,y,15-x,15-y); if (e<2) fr.push([x,y,z]); }
  const fim = new TH.InstancedMesh(geo, fm, fr.length); fr.forEach(([x,y,z],i) => { Mx.makeTranslation((x-7.5)*px,(y-7.5)*px,(z-1.5)*px); fim.setMatrixAt(i,Mx); }); fim.frustumCulled = false; g.add(fim);
  const cr = [[3,13],[4,12],[4,11],[5,10],[12,3],[11,4],[11,5],[10,6],[2,7],[3,7],[13,9],[12,9],[6,2],[7,3],[8,13],[9,14],[1,4],[14,12],[2,2],[13,1]];
  const cm = new TH.InstancedMesh(new TH.BoxGeometry(px*1.02,px*1.02,px*.4), new TH.MeshBasicMaterial({color:'#1a1222'}), cr.length);
  cr.forEach(([x,y],i) => { Mx.makeTranslation((x-7.5)*px,(y-7.5)*px,2.1*px); cm.setMatrixAt(i,Mx); }); cm.frustumCulled = false; cm.count = 0; g.add(cm);
  const pc = document.createElement('canvas'); pc.width = pc.height = 16; const px2 = pc.getContext('2d');
  const pt = new TH.CanvasTexture(pc); pt.magFilter = pt.minFilter = TH.NearestFilter; pt.generateMipmaps = false;
  const pane = new TH.Mesh(new TH.PlaneGeometry(3,3), new TH.MeshBasicMaterial({map:pt, side:TH.DoubleSide})); g.add(pane);
  const base = new VB(); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) base.add(x,-3,z,(x+z)%2?C.es:C.es2); base.build(g,1);
  g.position.y = .5; s.add(g);
  const it1 = itemModel('tether'), it2 = itemModel('tuning-fork'); it1.position.set(-4.2,1.5,0); it2.position.set(4.2,1.5,0); s.add(it1, it2);
  let stage = 0, last = 0, dye = '#a77ba7';
  const lab = ['New','Crack stage 1','Crack stage 2','Crack stage 3','Broken Rift Gate'];
  return {scene:s, cam:{target:V3(0,.6,0), dist:13, el:.25, az:.5, min:6, max:30},
    labels:[{t:'Anchor (portal block)', p:V3(0,3.3,0)},{t:'Tether', p:V3(-4.2,3.1,0)},{t:'Tuning Fork', p:V3(4.2,3.1,0)}],
    act(a, v){
      if (a === 'dye') dye = v;
      if (a === 'crack'){ stage = +v; cm.count = [0,6,12,20,20][stage]; const o = document.getElementById('crackv'); if (o) o.textContent = lab[stage]; }
      fm.color.set(dye); if (stage === 4) fm.color.multiplyScalar(.45);
    },
    update(t){
      if (t - last > .12 || !last){ last = t; const r = rng(Math.floor(t*8));
        for (let x=0;x<16;x++) for (let y=0;y<16;y++){ const sw = Math.sin((x+y)*.7 + t*2) * .5 + .5, rr = r();
          px2.fillStyle = stage === 4 ? `hsl(260,6%,${12+rr*8}%)` : rr > .94 ? '#e8dcff' : `hsl(${262+sw*20},${60+sw*20}%,${14+sw*16+rr*8}%)`; px2.fillRect(x,y,1,1); }
        pt.needsUpdate = true; }
      g.rotation.z = stage === 4 ? .06 : 0;
      it1.rotation.y = t; it2.rotation.y = -t; it1.position.y = 1.5 + Math.sin(t*1.5)*.2; it2.position.y = 1.5 + Math.cos(t*1.5)*.2;
    }};
};
SC.network = () => {
  const s = new TH.Scene(); lights(s); atmos(s,{R:30, seed:3});
  const vb = new VB(), sats = [];
  island(vb,0,0,0,6,C.es,2);
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2, x = Math.round(Math.cos(a)*22), z = Math.round(Math.sin(a)*22), y = (i%2)*2-1; island(vb,x,y,z,3,C.es,30+i); sats.push(V3(x,y+1.5,z)); }
  for (let x=-6;x<=6;x++) for (let z=-6;z<=6;z++){ vb.add(x+26,-18,z+18,C.grass); vb.add(x+26,-19,z+18,C.dirt); }
  for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) for (let y=-17;y<=-15;y++) if (Math.max(Math.abs(x),Math.abs(z))===2 || y===-15) vb.add(x+24,y,z+16,y===-15?'spruce_planks':'oak_planks');
  vb.build(s);
  const lit = new TH.MeshBasicMaterial({color:'#c58cff'}), dark = new TH.MeshLambertMaterial({color:'#4b4656'}), tuned = new TH.MeshBasicMaterial({color:'#7ce08a'});
  const paneOn = M('#b77dff',{glow:1}), paneOff = M('#1a1622',{flat:1}), ch = '#6b6a75';
  const portalAt = (p, ang) => { const g = new TH.Group(); g.position.copy(p); g.rotation.y = ang; blk(g,'rift_gate',0,-.4,0,{s:1.2}); const pn = bx(g,0,-.4,.61,.8,.8,.02,'#1a1622',{flat:1}); const c1 = blk(g,'chain',0,-.4,.64,{s:1.1}); c1.rotation.z = Math.PI/2; const c2 = blk(g,'chain',0,-.4,.64,{s:1.1}); s.add(g); return {pn, chains:[c1,c2]}; };
  const links = sats.map((p,i) => {
    const e = V3(Math.cos(i/6*Math.PI*2)*3.5, 1.6, Math.sin(i/6*Math.PI*2)*3.5);
    const crv = new TH.QuadraticBezierCurve3(p, p.clone().lerp(e,.5).add(V3(0,7,0)), e);
    const tube = new TH.Mesh(new TH.TubeGeometry(crv, 40, .09, 5), dark); s.add(tube);
    const a = portalAt(p, Math.atan2(e.x-p.x, e.z-p.z)), b = portalAt(e, Math.atan2(p.x-e.x, p.z-e.z));
    const pearl = itemModel('pearl',.03); s.add(pearl); pearl.visible = false;
    return {crv, tube, ends:[a,b], pearl, on:false};
  });
  const bp = V3(22,-16.5,20), be = V3(0,1.6,-1), bc = new TH.QuadraticBezierCurve3(be, V3(14,4,10), bp);
  s.add(new TH.Mesh(new TH.TubeGeometry(bc, 40, .09, 5), tuned)); portalAt(be,0).pn.material = paneOn; portalAt(bp,0).pn.material = paneOn;
  const bpearl = itemModel('pearl',.03); s.add(bpearl);
  const setL = (l,on) => { l.on = on; l.tube.material = on ? lit : dark; l.ends.forEach(e => { e.pn.material = on ? paneOn : paneOff; e.chains.forEach(c => c.visible = !on); }); l.pearl.visible = on; };
  const dr = dragonModel(); dr.scale.setScalar(.7); s.add(dr);
  let queue = [], qt = 0;
  const st = {t:'Links lit: 0 of 6', p:V3(0,16,0)};
  return {scene:s, cam:{target:V3(4,-2,4), dist:62, el:.55, az:.5, min:20, max:120},
    labels:[st,{t:'Eyrie', p:V3(0,4.5,0)},{t:'Satellite', p:sats[3].clone().add(V3(0,3,0))},{t:'Overworld base, tuned with a diamond', p:V3(26,-13,18)}],
    act(a){
      if (a === 'key'){ const l = links.find(l => !l.on && !queue.includes(l)); if (l) setL(l,true); }
      if (a === 'killnet'){ dr.visible = false; queue = links.filter(l => !l.on); qt = 0; }
      if (a === 'resetnet'){ queue = []; links.forEach(l => setL(l,false)); dr.visible = true; }
    },
    update(t,dt){
      if (queue.length){ qt -= dt; if (qt <= 0){ setL(queue.shift(), true); qt = .4; } }
      links.forEach((l,i) => { if (!l.on) return; const u = (t*.22 + i*.17) % 2, v = u > 1 ? 2-u : u; l.pearl.position.copy(l.crv.getPoint(v)); l.pearl.rotation.set(t*3,t*2,0); });
      const u = (t*.15) % 2; bpearl.position.copy(bc.getPoint(u > 1 ? 2-u : u));
      st.t = `Links lit: ${links.filter(l=>l.on).length} of 6` + (dr.visible ? '' : ' · dragon slain');
      const a = t*.3; dr.position.set(Math.cos(a)*9, 10, Math.sin(a)*9); dr.lookAt(Math.cos(a+.2)*9, 10, Math.sin(a+.2)*9); dr.userData.anim(t);
    }};
};
SC.village = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#0a0f1a', 60, 140); lights(s,.6,.7); atmos(s,{R:22, y0:0, h:16, seed:7, col:'#7cf0d8', top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB();
  const trail = (x,z) => [[1,0],[0,1],[-1,0],[0,-1],[.7,.7]].some(([a,b]) => { const t = x*a+z*b, d = Math.abs(x*b-z*a); return t>2.5 && t<9 && d<.8 && hn(x,z,3)>.25; });
  island(vb,0,0,0,11,(x,z,n,d) => { const w = wellTop(x,z,{heart:false}); if (w !== undefined) return w; return trail(x,z) ? C.sculk : (n>.95 ? 'cobbled_void_slate' : C.es); },6);
  island(vb,-15,-3,12,4,C.es,40);
  vb.build(s);
  const heart = blk(s,'well_heart',0,0,0,{s:.6});
  const fog = cloudBoxes(s, 18, 6, 1.1, '#2a8f80', .12, 5, 2.2);
  const fs = [0,1,2].map(i => { const m = firstModel(); const a = i*2.1 + .4; m.position.set(Math.cos(a)*5.2, .5, Math.sin(a)*5.2); m.userData.r0 = Math.atan2(-m.position.x, -m.position.z); m.rotation.y = m.userData.r0; m.scale.setScalar(.8); s.add(m); return m; });
  const mt = moteModel(); mt.position.set(7,2,-6); mt.scale.setScalar(2); s.add(mt);
  const tear = tearModel(); tear.position.set(-8,.5,6); tear.rotation.y = .6; s.add(tear);
  const ocean = tearSea(260), ot = ocean.material.map; ocean.rotation.x = -Math.PI/2; ocean.position.y = -14; s.add(ocean);
  const dfs = [0,1].map(i => { const d = drifterModel(); d.scale.setScalar(1.1); s.add(d); return d; });
  return {scene:s, cam:{target:V3(0,1,0), dist:50, el:.38, az:.7, min:12, max:100},
    labels:[{t:'Void Well', p:V3(0,1.8,-2.4)},{t:'Well Heart', p:V3(0,1.4,0)},{t:'The First', p:fs[0].position.clone().add(V3(0,5,0))},{t:'Void Motes', p:V3(7,5,-6)},{t:'Dimensional Tear', p:V3(-8,6.5,6)},{t:'Sculk trail', p:V3(6,1.5,.5)},{t:'Void-tear ocean', p:V3(18,-13,-14)},{t:'Void Drifter', p:V3()}],
    update(t,dt,L){
      const h = .9 + Math.sin(t*2)*.12; heart.scale.set(.6*h,.6*h,.6*h); heart.rotation.y = t*.6;
      fog.forEach(c => { c.position.x += c.userData.v*dt*.5; if (Math.hypot(c.position.x,c.position.z) > 7) c.position.x *= .6; });
      fs.forEach(f => f.userData.anim(t)); mt.userData.anim(t); tear.userData.anim(t);
      ot.offset.set(t*.004, t*.002);
      dfs.forEach((d,i) => { const a = t*.12 + i*3; d.position.set(Math.cos(a)*(16+i*6), -13.3, Math.sin(a)*(16+i*6)); d.lookAt(Math.cos(a+.1)*(16+i*6), -13.3, Math.sin(a+.1)*(16+i*6)); d.userData.anim(t); });
      L[7].p.copy(dfs[0].position).add(V3(0,1.5,0));
    }};
};
SC.lattice = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#020106');
  const N = 2200, B = 400, sp = new Float32Array(N*3), r = rng(9);
  for (let i=0;i<N*3;i++) sp[i] = (r()-.5)*B;
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3));
  const stars = new TH.Points(sg, new TH.PointsMaterial({color:'#8f87b8', size:2, sizeAttenuation:false})); s.add(stars);
  const cons = [];
  for (let c=0;c<26;c++){
    const g = new TH.Group(), pts = [], n = 4 + (r()*4|0);
    for (let i=0;i<n;i++) pts.push(V3((r()-.5)*60,(r()-.5)*60,(r()-.5)*30));
    const seg = []; for (let i=1;i<n;i++) seg.push(pts[i-1], pts[i]); if (n>4) seg.push(pts[0], pts[n-2]);
    const col = '#ffb840';
    g.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(seg), new TH.LineBasicMaterial({color:col, transparent:true, opacity:.8})));
    g.add(new TH.Points(new TH.BufferGeometry().setFromPoints(pts), new TH.PointsMaterial({color:'#ffffff', size:4, sizeAttenuation:false})));
    const th = r()*Math.PI*2, ph = Math.acos(r()*1.6-.8), D = 150 + r()*110; g.position.set(Math.sin(ph)*Math.cos(th)*D, Math.cos(ph)*D, Math.sin(ph)*Math.sin(th)*D); g.lookAt(0,0,0); s.add(g); cons.push(g);
  }
  const home = new TH.Group(), hp = [V3(0,0,0),V3(14,9,0),V3(28,3,6),V3(18,-12,4),V3(4,-10,-4)];
  home.add(new TH.LineLoop(new TH.BufferGeometry().setFromPoints(hp), new TH.LineBasicMaterial({color:'#59f2d9'})));
  home.add(new TH.Points(new TH.BufferGeometry().setFromPoints(hp), new TH.PointsMaterial({color:'#b5fff2', size:6, sizeAttenuation:false})));
  home.position.set(-30,-30,-170); s.add(home);
  const eye = new TH.Group();
  const ring = new TH.Mesh(new TH.TorusGeometry(60,3,8,48), new TH.MeshBasicMaterial({color:'#1c1830'})); ring.scale.set(1.6,1,1); eye.add(ring);
  eye.add(new TH.Mesh(new TH.CircleGeometry(16,32), new TH.MeshBasicMaterial({color:'#15122a', side:TH.DoubleSide})));
  eye.rotation.x = Math.PI/2; s.add(eye);
  const pos = V3(0,0,0), vel = V3(), hud = {t:'', hud:true};
  let sp0 = 0;
  return {scene:s, cam:{mode:'look', yaw:0, pitch:.05, fov:70},
    labels:[hud, {t:'Entry constellation: the way home', p:V3()}],
    update(t,dt,L,view){
      const cam = view.cam, dir = V3(0,0,-1).applyQuaternion(cam.quaternion);
      const idle = view.idle > .6 && !RM;
      sp0 += ((idle ? 1 : 0) - sp0) * Math.min(1, dt*(idle ? .5 : 3));
      const speed = sp0*45; vel.copy(dir).multiplyScalar(speed*dt); pos.add(vel);
      const wrap = (v,o) => { v.x = ((v.x - o.x + B/2) % B + B) % B - B/2 + o.x; v.y = ((v.y - o.y + B/2) % B + B) % B - B/2 + o.y; v.z = ((v.z - o.z + B/2) % B + B) % B - B/2 + o.z; };
      stars.position.set(-pos.x % B, -pos.y % B, -pos.z % B);
      for (let i=0;i<N;i++){ const ix=i*3; let x = sp[ix]+stars.position.x, y = sp[ix+1]+stars.position.y, z = sp[ix+2]+stars.position.z; if (x>B/2) sp[ix]-=B; if (x<-B/2) sp[ix]+=B; if (y>B/2) sp[ix+1]-=B; if (y<-B/2) sp[ix+1]+=B; if (z>B/2) sp[ix+2]-=B; if (z<-B/2) sp[ix+2]+=B; }
      sg.attributes.position.needsUpdate = true;
      cons.forEach(c => { c.position.addScaledVector(vel, -.08); });
      home.position.addScaledVector(vel, -.08);
      eye.position.set(0, 300, 0);
      hud.t = sp0 > .02 ? 'Locked: speeding toward the gate' : 'Look at a constellation to lock it';
      L[1].p.copy(home.position).add(V3(14,12,0));
    }};
};
SC.biomes = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#120a20', 100, 200); lights(s); atmos(s,{R:50, y0:-10, h:30, seed:9});
  const vb = new VB(), P = (R,a) => [Math.round(Math.cos(a)*R), Math.round(Math.sin(a)*R)];
  island(vb,0,0,0,4,C.es,1); for (let y=1;y<=5;y++) vb.add(0,y,0,C.obs);
  const L = [];
  let [x,z] = P(10,.2); island(vb,x,0,z,4,(a,b,n) => n > .75 ? 'chorus_loam' : C.es,2); L.push(['Chorus Grove · inside the domain',x,6,z]); const grove = [[x+1,z],[x-2,z+2],[x,z-2]];
  [x,z] = P(18,1.5); island(vb,x,-1,z,4,(a,b,n,d)=> d<1.5 ? 'void_well' : n > .8 ? 'worn_end_stone' : C.es,3); L.push(['First Margin · domain edge',x,3,z]);
  for (const a of [2.6, 3.6, 5.6]){ [x,z] = P(27,a); island(vb,x,-2+(a|0)%3,z,2.5+(a%1)*2,C.es,a*10|0); }
  [x,z] = P(27,3.6); L.push(['End Wastes',x,2,z]);
  [x,z] = P(38,4.4); island(vb,x,0,z,4.5,(a,b,n) => n > .75 ? 'tendril_mat' : C.es,5); L.push(['Void Kelp Forest · deep Wastes',x,3,z]);
  const r = rng(4); for (let i=0;i<14;i++){ const dx = Math.round((r()-.5)*7), dz = Math.round((r()-.5)*7), len = 4 + (r()*8|0); for (let k=1;k<=len;k++) vb.add(x+dx,-2-k-(Math.hypot(dx,dz)<2?3:0),z+dz,'void_tendril'); }
  [x,z] = P(40,5.3); island(vb,x,1,z,4,C.es,6); L.push(['Crystal Shelf',x,9,z]);
  for (let i=0;i<5;i++){ const dx = Math.round((r()-.5)*5), dz = Math.round((r()-.5)*5), h = 3+(r()*5|0); for (let k=1;k<=h;k++) vb.add(x+dx+(k>3?1:0),1+k,z+dz, k === h ? 'shelf_crystal_cluster' : 'shelf_crystal'); }
  [x,z] = P(42,.9); L.push(['Inverted Shelf · rare',x,8,z]);
  for (let dx=-7;dx<=7;dx++) for (let dz=-7;dz<=7;dz++) if (Math.hypot(dx,dz)<7.5) vb.add(x+dx,14,z+dz,C.es2);
  island(vb,x-2,13,z+1,3.5,null,8,{inv:false}); island(vb,x+3,13,z-2,2.5,null,9);
  vb.build(s);
  const reach = [];
  const grp = new TH.Group(); s.add(grp); grove.forEach(([gx,gz]) => chorusPlant(grp,gx,.5,gz,.6));
  for (const R of [14, 22, 33]){ const m = new TH.Mesh(new TH.RingGeometry(R-.15,R+.15,96), new TH.MeshBasicMaterial({color: R===22?'#c58cff':'#5b4f80', side:TH.DoubleSide, transparent:true, opacity:.6})); m.rotation.x = -Math.PI/2; m.position.y = -7; s.add(m); }
  return {scene:s, cam:{target:V3(4,0,4), dist:100, el:.6, az:3.6, min:30, max:170},
    labels:[{t:'Eyrie', p:V3(0,8,0)}, ...L.map(([t,a,b,c]) => ({t, p:V3(a,b,c)})), {t:'Domain edge', p:V3(0,-6.5,22)}],
    update(t){ reach.forEach((m,i) => m.position.y = m.userData.y0 + Math.sin(t*.4+i)*.8); }};
};
SC.beast = () => {
  const s = new TH.Scene(); lights(s,.8,.8); atmos(s,{R:6, y0:0, h:8, n:60, seed:11, size:2.5});
  const ped = new VB(); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x,z)<3.6) ped.add(x,-.5,z,(x+z)%2?C.es:C.es2); const pg = new TH.Group(); ped.build(pg,.9); s.add(pg);
  const cache = {}; let cur = null, key = '';
  const lab = {t:'', p:V3()}, st = {key:'first'};
  const show = k => {
    if (cur) s.remove(cur);
    cur = cache[k] || (cache[k] = BEASTS[k][1]()); key = k; cur.position.set(0,0,0); s.add(cur);
    lab.t = BEASTS[k][0]; lab.p.set(0, 2, 0);
    document.querySelectorAll('#pick button').forEach(b => b.setAttribute('aria-pressed', b.dataset.k === k));
    // frame it once the real model is there (its file loads on first pick)
    const m = cur; mobsReady(m, () => { if (cur !== m) return; m.position.set(0,0,0); m.updateMatrixWorld(true);
      const b = objBox(m), h = b.max.y - b.min.y, w = Math.max(b.max.x-b.min.x, b.max.z-b.min.z);
      m.position.y = -b.min.y; pg.position.y = 0;
      view && (view.tgt.set(0, h/2, 0), view.dist = Math.max(h, w)*2.1 + 2, view.dirty = true);
      lab.p.set(0, h + .8, 0); });
  };
  let view = null;
  return {scene:s, cam:{target:V3(0,2.5,0), dist:12, el:.2, az:.6, min:3, max:40}, labels:[lab],
    init(v){ view = v; const p = v.el.closest('figure').querySelector('#pick'); if (p && !p.children.length) p.innerHTML = Object.entries(BEASTS).map(([k,[n]]) => `<button type="button" data-act="pick" data-k="${k}">${n}</button>`).join(''); show(key || 'first'); },
    act(a, v){ if (a === 'pick') show(v); },
    update(t){ if (cur && cur.userData.anim) cur.userData.anim(t); }};
};

// ---------- films: scripted, seekable 3D animations ----------
const ss = x => x <= 0 ? 0 : x >= 1 ? 1 : x*x*(3-2*x);
const seg = (t, a, b) => ss((t-a)/(b-a));
function kf(keys, t){
  if (t <= keys[0][0]) return V3(keys[0][1], keys[0][2], keys[0][3]);
  for (let i=1;i<keys.length;i++){ const a = keys[i-1], b = keys[i]; if (t <= b[0]){ const u = ss((t-a[0])/(b[0]-a[0])); return V3(a[1]+(b[1]-a[1])*u, a[2]+(b[2]-a[2])*u, a[3]+(b[3]-a[3])*u); } }
  const z = keys[keys.length-1]; return V3(z[1], z[2], z[3]);
}
function flag(col){ const g = new TH.Group(); blk(g,'spruce_fence',0,.6,0,{s:1.2}); blk(g,'spruce_fence',0,1.8,0,{s:1.2}); bx(g,.45,2.1,0,.8,.5,.06,col); return g; }
// A puff of the game's own particles (portal for violet, end_rod for pale or cyan, dragon_breath for pink): sprites of the
// real particle texture, one shared material (so .material.opacity / .color still work), spread over a unit sphere.
function burstKind(col){ const c = new TH.Color(bcol(col)), h = {}; c.getHSL(h);
  if (h.s < .25 || (h.h > .42 && h.h < .58)) return 'end_rod'; if (h.h > .8 || h.h < .05) return 'dragon_breath'; return 'portal'; }
function burst(s, col, kind){
  const ks = window.BLK.particles[kind || burstKind(col)], g = new TH.Group(), r = rng(11);
  const mat = new TH.SpriteMaterial({map:btex(ks[Math.min(ks.length-1, 3)]), color:bcol(col), transparent:true, opacity:0, depthWrite:false, blending:TH.AdditiveBlending});
  for (let i=0;i<26;i++){ const sp = new TH.Sprite(mat), v = V3(r()-.5, r()-.5, r()-.5).normalize().multiplyScalar(.35 + r()*.65); sp.position.copy(v); sp.scale.setScalar(.18 + r()*.16); g.add(sp); }
  g.material = mat; s.add(g); return g;
}
const showBurst = (m, p, k) => { m.visible = k > 0 && k < 1; m.position.copy(p); m.scale.setScalar(.5 + k*4); m.material.opacity = (1-k)*.8; };
const clock = s => { s = Math.round(s); if (s >= 3600) return `${(s/3600).toFixed(1)} h`; return `${Math.floor(s/60)}:${String(s%60).padStart(2,'0')}`; };

SC.film_walk = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0d0a16'); lights(s,.8,.8);
  const vb = new VB(), LN = 2.5, LO = 20, LE = 160, sp = 4.3;
  for (let x=0;x<=LN;x++) for (let z=-1;z<=1;z++){ vb.add(x,16,z,hn(x,z,1)>.8?'magma_block':'netherrack'); }
  for (let x=0;x<=LO;x++) for (let z=-1;z<=1;z++){ vb.add(x,8,z,C.grass); vb.add(x,7,z,C.dirt); }
  for (let x=0;x<=LE;x++) for (let z=-1;z<=1;z++){ if (hn(x,z,4) > .93) continue; vb.add(x,0,z,(x>>3)%2?C.es:C.es2); if (hn(x,0,8)>.6) vb.add(x,-1,z,C.es); }
  vb.build(s);
  const tracks = [[16,LN,'#ff7a5a','Nether','125 blocks',125],[8,LO,'#7ce08a','Overworld','1,000 blocks',1000],[0,LE,'#c58cff','End','8,000 blocks',8000]];
  const W = tracks.map(([y,L,c]) => { const p = person(); p.position.set(0,y+.5,0); p.rotation.y = Math.PI/2; s.add(p); const f = flag(c); f.position.set(L,y+.5,-1.2); s.add(f); return p; });
  const pa = new TH.Group(); blk(pa,'rift_gate',0,0,0,{s:1.2}); const pp = bx(pa,.61,0,0,.02,.8,.8,'#b77dff',{glow:1}); bx(pa,-.61,0,0,.02,.8,.8,'#b77dff',{glow:1}); pa.position.set(1.5,1.1,1.8); s.add(pa);
  const pb = pa.clone(); pb.position.set(LE-1.5,1.1,1.8); s.add(pb);
  const pearl = itemModel('pearl',.03), fl = burst(s,'#c58cff'); s.add(pearl);
  const labs = tracks.map(() => ({t:'', p:V3(), al:1}));
  const dur = 30;
  // End walker position: walk at 4 u/s from 2s, x4 fast-forward from 11s
  const endX = t => t < 2 ? 0 : t < 11 ? (t-2)*4 : Math.min(LE, 36 + (t-11)*18);
  return {scene:s, cam:{fov:50}, labels:[...labs],
    film:{dur, steps:[
      [0,'One trip: 1,000 blocks in the Overworld. The same start and end, in all three dimensions.'],
      [2.5,'In the Nether it is 125 blocks: about 30 seconds on foot.'],
      [5,'In the Overworld it is 1,000 blocks: about 4 minutes.'],
      [9,'In the End it is 8,000 blocks: about half an hour. Fast-forwarding…'],
      [20,'The End is never a walking shortcut. It is fast only through portals and the Lattice.'],
      [23,'Build a portal pair once, and the same trip is one ender pearl.']],
      cam(t){
        if (t < 9) return {p:kf([[0,-6,22,34],[8,6,20,32]],t), t:V3(8,8,0)};
        if (t < 21){ const x = endX(t); return {p:V3(x-8, 9, 18), t:V3(x+6, 1, 0)}; }
        if (t < 24.2) return {p:kf([[21,-9,9,13],[24,-7,8,11]],t), t:V3(5,1.5,0)};
        return {p:kf([[24.2,LE-14,9,13],[30,LE-12,8,11]],t), t:V3(LE-3,1.5,0)};
      }},
    update(T,dt,L,v){
      const t = this.ft, ox = [Math.min(LN,Math.max(0,t-2)*4), Math.min(LO,Math.max(0,t-2)*4), endX(t)];
      const tel = t > 24;
      W.forEach((p,i) => {
        let x = ox[i];
        if (i === 2 && t > 22.5){ x = tel ? LE-3 : 0; }
        p.position.x = x; p.userData.walk(T, t > 2 && x > 0 && x < tracks[i][1] && !(i===2 && t>22.5));
        const fr = Math.min(1, x/tracks[i][1]), secs = fr*tracks[i][5]/sp;
        L[i].p.set(x, tracks[i][0]+3, 0);
        L[i].t = `${tracks[i][3]} · ${tracks[i][4]} · ${fr >= 1 ? clock(tracks[i][5]/sp) + ' ✓' : clock(secs)}`;
        if (i === 2 && t > 22.5) L[i].t = tel ? 'End · one pearl · instant' : 'End · throw a pearl';
      });
      pa.visible = pb.visible = t > 21.5;
      pearl.visible = t > 23 && t < 24; pearl.position.set(1.5 + (t-23)*.5, 2.5 + Math.sin((t-23)*Math.PI), 0);
      showBurst(fl, V3(LE-3,1.5,0), (t-24)/.7);
    }};
};

SC.film_entry = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#1a1430'); lights(s,.8,.85);
  const vb = new VB();
  for (let x=-22;x<=22;x++) for (let z=-22;z<=22;z++){ if (Math.hypot(x,z) > 22 - hn(x,z,2)*2) continue; vb.add(x,0,z,C.grass); vb.add(x,-1,z,C.dirt); }
  for (let dx=-3;dx<=3;dx++) for (let dz=-3;dz<=3;dz++){ vb.add(dx,1,dz, hn(dx,dz,2) > .6 ? 'cracked_stone_bricks' : 'stone_bricks'); if (Math.max(Math.abs(dx),Math.abs(dz))===3 && (dx+dz)%2===0){ vb.add(dx,2,dz,C.es); vb.add(dx,3,dz,C.es2); } }
  for (const [x,z] of [[-1,-1],[0,-1],[-1,0],[0,0]]) vb.add(x,1.6,z,C.frame);
  island(vb,0,40,0,6,C.es,3);
  for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ if (Math.max(Math.abs(dx),Math.abs(dz))===2 && !(dz===2 && Math.abs(dx)<1)) { vb.add(dx,41,dz,C.pur); vb.add(dx,42,dz,C.pur2); } }
  island(vb,40,42,-24,9,(x,z,n,d)=> { if (n > .92) plant(vb,40+x,43,-24+z,n); return C.es; },7);
  for (let i=0;i<4;i++){ const a = i*Math.PI/2+.4; for (let y=43;y<=48;y++) vb.add(40+Math.round(Math.cos(a)*6),y,-24+Math.round(Math.sin(a)*6),C.obs); }
  vb.build(s);
  const eyes = [[-.5,-.5],[.5,-.5],[-.5,.5],[.5,.5]].map(([x,z]) => { const e = itemModel('eye',.03); e.position.set(x-.5,2.3,z-.5); s.add(e); return e; });
  const pane = bx(s,-.5,1.9,-.5,1.9,.1,1.9,'#1c0f3a',{glow:1});
  const pl = person(); s.add(pl);
  const eye = itemModel('eye',.04); s.add(eye);
  const mk = (x,y,z,ry) => { const g = new TH.Group(); g.position.set(x,y,z); g.rotation.y = ry; blk(g,'rift_gate',0,0,-.45,{s:1.5}); const p = bx(g,0,0,.31,1.1,1.1,.02,'#1a1622',{flat:1}); const c = [blk(g,'chain',0,0,.34,{s:1.4}), blk(g,'chain',0,0,.34,{s:1.4})]; c[0].rotation.z = Math.PI/2; s.add(g); return {p,c}; };
  const A = mk(1.5,42,1.9,0), B = mk(37,44,-20,0);
  const on = M('#b77dff',{glow:1}), off = M('#1a1622',{flat:1});
  const key = itemModel('trial-key',.09); s.add(key);
  const dr = dragonModel(); dr.scale.setScalar(.7); s.add(dr);
  const fl = burst(s,'#3fae8f'), fl2 = burst(s,'#c58cff'), pearl = itemModel('pearl',.03); s.add(pearl);
  const dur = 30;
  return {scene:s, cam:{fov:50}, labels:[{t:'Overworld: a satellite (Threshold Stronghold)', p:V3(0,6,0)},{t:'End: the matching satellite island', p:V3(0,46,0)},{t:'The Eyrie', p:V3(40,52,-24)}],
    film:{dur, steps:[
      [0,'Throw an Eye of Ender. It flies to the nearest satellite, a small Threshold Stronghold with pillagers camped round its stair, not to the main stronghold.'],
      [4,'Take the Cluster Chart from the storeroom chest and go down to the portal room.'],
      [8,'The 2×2 frame takes two to four Eyes. Step in.'],
      [11.5,'You land at 8× your Overworld position, in a quiet arrival room on the matching island.'],
      [15,'The room’s portal half is chained. A waystone outside, an extra Rift Gate, hops you to the Keeper’s dungeon under an End island; beat the Keeper (or clear an offshoot dungeon) and use the Threshold Key on the chain; the dragon’s death frees it too.'],
      [18,'Its partner on the Eyrie lights. Throw a pearl through.'],
      [22,'You’re on the Eyrie, under the dragon. Kill it later and every link on the island lights.']],
      cam(t){ return {p:kf([[0,-10,14,26],[9,-4,10,16],[11,-4,30,22],[13,-6,48,18],[17,8,50,16],[20,24,54,6],[30,50,56,4]],t), t:kf([[0,-3,1,0],[9,-1,1,0],[12,0,41,0],[17,4,42,0],[20,30,44,-18],[30,40,45,-24]],t)}; }},
    update(T){
      const t = this.ft;
      const st = V3(-14,1,12), fr = V3(-.5,1,-.5);
      eye.visible = t < 4; eye.position.copy(kf([[0,-14,3,12],[3.5,-.5,4,-.5]],t)); eye.rotation.set(T*2,T*3,0);
      eyes.forEach((e,i) => e.visible = t > 8 + i*.6);
      pane.material = t > 10.5 ? M('#6a3fd0',{glow:1}) : M('#1c0f3a',{glow:1});
      let p, walking = false;
      if (t < 11){ p = kf([[0,-14,1,12],[4,-14,1,12],[8,-2,1,1],[10.5,-.5,1,-.5]],t); walking = t > 4 && t < 10.5; }
      else if (t < 18.8){ p = kf([[11,-.5,41,-.5],[12,-.5,41,-.5],[14.5,1,41,.8]],t); walking = t > 12 && t < 14.5; }
      else p = kf([[18.8,37,43,-17],[19.5,37,43,-17],[22,39,43,-21]],t);
      pl.position.copy(p); pl.visible = !(t > 10.8 && t < 11.6) && !(t > 18.5 && t < 18.9); pl.userData.walk(T, walking);
      pl.rotation.y = t < 11 ? Math.atan2(fr.x-st.x, fr.z-st.z) : t < 19 ? .6 : Math.PI;
      showBurst(fl, V3(-.5,2,-.5), (t-10.6)/.8);
      showBurst(fl2, V3(37,44,-19), (t-18.6)/.8);
      key.visible = t > 15 && t < 16.5; key.position.set(1.3,42.2+(t-15)*.2,1.5); key.rotation.y = T*2;
      const lit = t > 16.2, litB = t > 17;
      A.p.material = lit ? on : off; A.c.forEach(c => c.visible = !lit);
      B.p.material = litB ? on : off; B.c.forEach(c => c.visible = !litB);
      pearl.visible = t > 17.8 && t < 18.6; pearl.position.copy(kf([[17.8,1.2,42.6,1.2],[18.6,1.5,42,1.9]],t));
      const a = T*.3; dr.position.set(40+Math.cos(a)*10, 54, -24+Math.sin(a)*10); dr.lookAt(40+Math.cos(a+.2)*10, 54, -24+Math.sin(a+.2)*10); dr.userData.anim(T);
    }};
};

SC.film_void = () => {
  const s = new TH.Scene(); lights(s,.75,.8); atmos(s,{R:30, y0:0, h:20, seed:14});
  const vb = new VB();
  island(vb,0,12,0,6,C.es,2); island(vb,34,12,-6,5,C.es,5);
  for (let x=-16;x<=16;x++) for (let z=-12;z<=12;z++){ if (Math.hypot(x*.8,z) > 13) continue; vb.add(x,-40,z,C.grass); vb.add(x,-41,z,C.dirt); }
  for (let i=0;i<3;i++) for (let y=-39;y<=-37;y++) vb.add(6+i,y,4,'oak_planks');
  vb.build(s);
  const sea = tearSea(140), ot = sea.material.map; sea.rotation.x = -Math.PI/2; s.add(sea);
  const pl = person(), pl2 = person('#d04f4f'), dfr = drifterModel(); s.add(pl, pl2, dfr); dfr.scale.setScalar(1.4);
  const sp = burst(s,'#8b6fd8'), ar = burst(s,'#7ce08a');
  const bottle = itemModel('void-tears',.1); s.add(bottle);
  const dur = 26;
  const L1 = {t:'End (8,000, 8,000)', p:V3(0,16,0)}, L2 = {t:'Overworld (1,000, 1,000)', p:V3(3,-35,0), hide:true};
  return {scene:s, cam:{fov:50}, labels:[{t:'Void-tear ocean', p:V3(-14,1,10)}, L1, L2, {t:'Ridden large Void Drifter', p:V3(), hide:true}],
    film:{dur, steps:[
      [0,'Below every island lies the void-tear ocean, everywhere in the End.'],
      [3,'Fall in and you are not killed.'],
      [5.5,'You surface in the Overworld at End ÷ 8, often tens of thousands of blocks from home. That is the cost of the fall.'],
      [11,'A large Void Drifter carries you across instead. Riding it never triggers the transport.'],
      [18,'Ride it like a horse: steer with the keys, sprint, and hold jump for a leap that throws you ashore. This is the grounded player’s boat.'],
      [21.5,'Bottle the tears while you are in the End. Drinking one is a panic button back to spawn.']],
      cam(t){ return {p:kf([[0,-4,18,30],[4,6,8,30],[6,6,-28,28],[10,8,-30,26],[11.5,10,20,34],[18,26,22,30],[26,34,22,24]],t), t:kf([[0,4,8,0],[4,7,2,0],[6,5,-39,0],[10,5,-39,0],[11.5,12,4,-2],[18,24,4,-4],[26,32,10,-6]],t)}; }},
    update(T,dt,L){
      const t = this.ft;
      let p = kf([[0,-2,13,0],[2.5,6.5,13,0],[3.2,7.5,13,0],[5,8,0,0]],t);
      if (t > 5.6) p = V3(5,-39,1);
      pl.position.copy(p); pl.visible = t < 5.1 || (t > 6 && t < 11); pl.userData.walk(T, t < 2.5 || (t>6.2&&t<8)); pl.rotation.y = Math.PI/2;
      if (t > 6.2 && t < 8) pl.position.x = 5 - (t-6.2)*1.2;
      showBurst(sp, V3(8,0,0), (t-4.8)/.8); showBurst(ar, V3(5,-38,1), (t-5.6)/.8);
      L2.hide = !(t > 5.8 && t < 11); L1.hide = t > 5.5 && t < 11;
      const dx = kf([[11,6,0,0],[12.5,6,0,0],[19,28,0,-4]],t);
      dfr.visible = t > 10.5; dfr.position.set(dx.x, .3, dx.z); dfr.rotation.y = Math.PI/2 - .15; dfr.userData.anim(T);
      pl2.visible = t > 10.5;
      if (t < 12.5) pl2.position.copy(kf([[10.5,3,13,2],[12,6,1,0]],t)); else pl2.position.set(dx.x, 1, dx.z);
      if (t > 19.5) pl2.position.copy(kf([[19.5,28,1,-4],[20.5,30,13,-5],[22,32,13,-6]],t));
      pl2.rotation.y = Math.PI/2;
      L[3].hide = !(t > 11 && t < 20); L[3].p.copy(dfr.position).add(V3(0,3,0));
      bottle.visible = t > 21.5; bottle.position.set(31.5, 15.5 + Math.sin(T*2)*.15, -5); bottle.rotation.y = T;
      ot.offset.set(T*.004, T*.002);
    }};
};

SC.film_cross = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0a0814'); lights(s,.8,.8);
  const mkTex = (f, n) => { const c = document.createElement('canvas'); c.width = c.height = 32; const x = c.getContext('2d'), r = rng(n); for (let i=0;i<32;i++) for (let j=0;j<32;j++){ x.fillStyle = f(r()); x.fillRect(i,j,1,1); } const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.magFilter = TH.NearestFilter; t.repeat.set(24,6); return t; };
  const layer = (y, map, op) => { const m = new TH.Mesh(new TH.BoxGeometry(130,1,26), new TH.MeshLambertMaterial({map, transparent:op<1, opacity:op})); m.position.set(10,y,0); s.add(m); return m; };
  bx(s,10,0,0,130,1,26,C.grass); // the Overworld layer: grass, one texture per block
  layer(24, mkTex(v => v>.86?'#d9d3a1':`hsl(258,40%,${8+v*6}%)`, 2), .85);
  const lp = new Float32Array(900*3), r = rng(3); for (let i=0;i<900;i++){ lp[i*3] = -55 + r()*130; lp[i*3+1] = 44 + r()*14; lp[i*3+2] = -13 + r()*26; }
  const lg = new TH.BufferGeometry(); lg.setAttribute('position', new TH.BufferAttribute(lp,3)); s.add(new TH.Points(lg, new TH.PointsMaterial({color:'#b9b0e8', size:2, sizeAttenuation:false})));
  const vb = new VB();
  for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++){ vb.add(-44+dx,1,dz,'oak_planks'); vb.add(-44+dx,2,dz,'oak_planks'); vb.add(-44+dx,3,dz,'spruce_planks'); }
  island(vb,-44,25,0,3,C.es,4); island(vb,-36,25,1,3.5,C.es,6);
  // A First well (the way into the Lattice since Dec 20): the Void Well itself, its rim of worn bricks.
  voidWell(vb,-36,26,1,{apron:false});
  vb.build(s);
  const fg = flag('#f0b648'); fg.position.set(66,.5,0); s.add(fg);
  const con = (x, col) => { const pts = [V3(0,0,0),V3(3,2,0),V3(6,0,1),V3(4,-3,0),V3(1,-2,-1)].map(p => p.add(V3(x,51,-2))); s.add(new TH.LineLoop(new TH.BufferGeometry().setFromPoints(pts), new TH.LineBasicMaterial({color:col}))); };
  con(-38,'#f0b648'); con(63,'#ffffff');
  const pl = person(); s.add(pl);
  const trail = []; for (let i=0;i<14;i++) trail.push(spark(s,'end_rod','#e0d4ff',.6));
  const b1 = burst(s,'#4c3aa0'), b2 = burst(s,'#f0b648'), b3 = burst(s,'#1f8a7a');
  const hud = {t:'', hud:true};
  const dur = 34;
  const path = t => {
    if (t < 4) return [V3(-44,4,0), false];
    if (t < 7) return [kf([[4,-44,4,0],[6.5,-44,26,0]],t), false];
    if (t < 10) return [kf([[7,-44,26,0],[9.5,-35.5,26,0]],t), true];
    if (t < 12) return [kf([[10,-35.5,26,0],[11.8,-35.5,48,0]],t), false];
    if (t < 21) return [kf([[12,-35.5,48,0],[20.5,64,48,0]],t), false];
    if (t < 25) return [kf([[21,64,48,0],[24.5,64,1,0]],t), false];
    return [V3(64,1,0), false];
  };
  const tm = t => t < 12 ? '' : t < 21 ? `Lattice · ${clock(Math.min(1,(t-12)/8.5)*18)} of ~0:18` : '';
  return {scene:s, cam:{fov:50}, labels:[{t:'Overworld', p:V3(-55,2,12)},{t:'End · coordinates × 8', p:V3(-55,26,12)},{t:'The Lattice', p:V3(-55,52,12)},{t:'Home', p:V3(-44,7,0)},{t:'A First well', p:V3(-35.5,29.5,1)},{t:'Target · 200,000 blocks away', p:V3(66,5,0)},{t:'Way home', p:V3(-36,55,-2)}, hud],
    film:{dur, steps:[
      [0,'The goal: a spot 200,000 blocks away in the Overworld. On foot that is about 13 hours.'],
      [4,'Drink a Potion of Dimensional Phase: up one dimension, coordinates × 8.'],
      [7,'Lock the target’s star through a First-sight spyglass, then walk to a First well. A Drifting Ender Eye or a Wayfinder points the way.'],
      [10,'Step into its liquid. You sink for a moment and the Lattice takes you (a Sealed First Liquid does the same anywhere in the End).'],
      [12,'A 2-second hold under the constellations, then the flight: 1.6 million End blocks in 16 seconds, the longest a trip lasts.'],
      [21,'Drink Spatial Anchoring: shift down while keeping your absolute X and Z.'],
      [25,'You arrive at the true Overworld coordinates: seconds in the Lattice instead of 13 hours on foot.']],
      cam(t){
        const [p] = path(t);
        if (t < 12) return {p:kf([[0,-30,20,48],[11,-28,36,46]],t), t:kf([[0,-40,8,0],[11,-38,34,0]],t)};
        if (t < 21) return {p:V3(p.x-14, 54, 34), t:V3(p.x+6, 46, 0)};
        return {p:kf([[21,52,40,50],[25,48,18,52],[34,10,40,95]],t), t:kf([[21,64,30,0],[25,64,6,0],[34,10,24,0]],t)};
      }},
    update(T){
      const t = this.ft, [p, w] = path(t);
      pl.position.copy(p); pl.userData.walk(T, w); pl.rotation.y = Math.PI/2;
      pl.visible = !(t > 11.6 && t < 12.1);
      trail.forEach((m,i) => { const q = path(t - (i+1)*.08)[0]; m.position.copy(q).add(V3(0,1,0)); m.visible = t > 12.2 && t < 20.8; });
      showBurst(b1, V3(-44,5,0), (t-4)/.8); showBurst(b2, V3(-35.5,27,1), (t-11.4)/.8); showBurst(b3, V3(64,48,0), (t-21)/.8);
      hud.t = tm(t);
    }};
};

// ---------- atmosphere and extra scenes ----------
function skyBg(top, bot){
  const c = document.createElement('canvas'); c.width = 2; c.height = 256; const x = c.getContext('2d');
  const g = x.createLinearGradient(0,0,0,256); g.addColorStop(0, top); g.addColorStop(.6, bot); g.addColorStop(1, bot); x.fillStyle = g; x.fillRect(0,0,2,256);
  const t = new TH.CanvasTexture(c); return t;
}
function atmos(s, o={}){
  const R = o.R || 40, n = o.n || 220, r = rng(o.seed || 17);
  // o.biome: the biome's own sky and fog colours (data/endoverhaul/worldgen/biome) and its ambient particle
  const bi = o.biome && window.BLK.biomes[o.biome];
const top = o.top || (bi && bi.sky_color) || '#0d3038', bot = o.bot || (bi && bi.fog_color && '#' + new TH.Color(bi.fog_color).multiplyScalar(.45).getHexString()) || '#07181f';
  s.background = skyBg(top, bot); if (!o.top) s.userData.dome = [top, bot];
  const sp = new Float32Array(1400*3);
  for (let i=0;i<1400;i++){ const th = r()*Math.PI*2, ph = Math.acos(r()*2-1), d = 600; sp[i*3] = Math.sin(ph)*Math.cos(th)*d; sp[i*3+1] = Math.cos(ph)*d; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*d; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3));
  // stars: the mod's own void star sprite
  const stars = new TH.Points(sg, new TH.PointsMaterial({map:btex('m:env/void_star'), color:'#ffffff', size:5, sizeAttenuation:false, fog:false, transparent:true, depthWrite:false, alphaTest:.05})); s.add(stars);
  const pp = new Float32Array(n*3), sd = [];
  for (let i=0;i<n;i++){ pp[i*3] = (r()-.5)*R*2; pp[i*3+1] = (o.y0 ?? -6) + r()*(o.h || 26); pp[i*3+2] = (r()-.5)*R*2; sd.push(.3 + r()*.8); }
  const pg = new TH.BufferGeometry(); pg.setAttribute('position', new TH.BufferAttribute(pp,3));
  // drifting motes: the biome's ambient particle (or the portal particle), as the real particle texture
  const pk = window.BLK.particles[o.particle || (bi && bi.particle) || 'portal'] || window.BLK.particles.portal;
  const pts = new TH.Points(pg, new TH.PointsMaterial({map:btex(pk[Math.min(pk.length-1, 2)]), color:o.col || '#d9a8ff', size:(o.size || 3)*3, sizeAttenuation:false, transparent:true, opacity:.85, depthWrite:false, blending:TH.AdditiveBlending})); s.add(pts);
  const y0 = o.y0 ?? -6, h = o.h || 26;
  (s.userData.tick = s.userData.tick || []).push((T,dt) => {
    for (let i=0;i<n;i++){ pp[i*3+1] += sd[i]*dt*.8; pp[i*3] += Math.sin(T*.5 + i)*dt*.3; if (pp[i*3+1] > y0 + h) pp[i*3+1] = y0; }
    pg.attributes.position.needsUpdate = true; stars.rotation.y = T*.004;
  });
}
function beamBetween(m, a, b){ const d = b.clone().sub(a), L = d.length(); m.position.copy(a).add(b).multiplyScalar(.5); m.scale.set(1, L, 1); m.quaternion.setFromUnitVectors(V3(0,1,0), d.normalize()); }
const beamMesh = (s, col, w=.18) => { const m = new TH.Mesh(new TH.CylinderGeometry(w, w, 1, 8), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.85, blending:TH.AdditiveBlending, depthWrite:false})); s.add(m); return m; };

SC.film_tether = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:24, seed:8});
  const vb = new VB(); island(vb,0,0,0,11,(x,z,n)=> n>.96?'chorus_loam':C.es,3); vb.build(s);
  chorusPlant(s,-6,.5,-5,.8); chorusPlant(s,7,.5,-6,.7);
  const an = new TH.Group(); blk(an,'rift_gate',0,-.2,0,{s:1.2}); const pane = bx(an,0,-.2,.61,.8,.8,.02,'#b77dff',{glow:1}); an.position.set(-6,1.3,2); s.add(an);
  const pl = person(); s.add(pl);
  const T1 = itemModel('tether',.07), T2 = itemModel('tether',.07), SV = itemModel('severed-tether',.07); s.add(T1,T2,SV);
  const b1 = burst(s,'#c58cff'), b2 = burst(s,'#3fd0b0');
  const L1 = {t:'Tether · generation 1', p:V3()}, L2 = {t:'', p:V3(), hide:true};
  return {scene:s, cam:{fov:50}, labels:[{t:'Anchor', p:V3(-6,3.4,2)}, L1, L2],
    film:{dur:24, steps:[
      [0,'A portal pair is one item until placed.'],
      [1.5,'Place it: the Anchor goes into the world and you keep the Tether, a normal item.'],
      [5,'Drop it, store it, trade it, die with it. Here it is lost far from home.'],
      [10,'Walk back to the Anchor. Its partner isn’t placed, so it can recall.'],
      [13,'Sneak + right-click: a fresh Tether is minted at the Anchor and the generation ticks up.'],
      [16,'Every older Tether becomes a Severed Tether, inert, naming the Anchor that reclaimed it. Recall’s only cost is the walk back.']],
      cam(t){ return {p:kf([[0,-2,10,20],[9,6,11,20],[12,-2,9,16],[24,0,11,18]],t), t:kf([[0,-4,2,1],[9,3,1,2],[12,-4,2,2],[24,0,1,2]],t)}; }},
    update(T){
      const t = this.ft;
      const p = kf([[0,-4,1,4],[2,-4,1,4],[7,7,1,5],[8,7,1,5],[12,-4.5,1,4]],t);
      pl.position.copy(p); pl.userData.walk(T, (t>2&&t<7)||(t>8&&t<12)); pl.rotation.y = t < 7.5 ? Math.PI/2 : -Math.PI/2;
      pl.scale.y = t > 12.6 && t < 14 ? .82 : 1;
      an.visible = t > 1.5; an.scale.setScalar(t < 2.2 ? Math.max(.01,(t-1.5)/.7) : 1);
      showBurst(b1, V3(-6,1.8,2), (t-1.5)/.8); showBurst(b2, V3(-6,1.8,2), (t-13)/.8);
      pane.material = M('#b77dff',{glow:1});
      const hand = p.clone().add(V3(.5,1.4,.3)), drop = V3(7.5,1.4,6);
      T1.visible = t > 1.8 && t < 16; T1.position.copy(t < 7.6 ? hand : drop); T1.position.y += t > 7.6 ? Math.sin(T*2)*.12 : 0; T1.rotation.y = T;
      SV.visible = t >= 16; SV.position.copy(drop); SV.rotation.y = T*.3;
      T2.visible = t > 13; T2.position.copy(t < 14.5 ? V3(-6,2.6+(t-13)*.4,2) : hand); T2.rotation.y = T;
      L1.p.copy(t < 16 ? T1.position : T2.position).add(V3(0,1,0)); L1.t = t < 16 ? 'Tether · generation 1' : 'Tether · generation 2';
      L2.hide = t < 16; L2.t = 'Severed Tether · reclaimed by its Anchor'; L2.p.copy(drop).add(V3(0,1.2,0));
    }};
};
SC.sky = () => {
  const s = new TH.Scene(); s.background = skyBg('#050818','#1a2246'); lights(s,.35,.3);
  const vb = new VB(), r = rng(31);
  for (let x=-30;x<=30;x++) for (let z=-30;z<=30;z++){ if (Math.hypot(x,z) > 30) continue; vb.add(x,-1,z, hn(x,z,1)>.9?'moss_block':C.grass); }
  for (let i=0;i<10;i++){ const a = r()*Math.PI*2, d = 8 + r()*18, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); for (let y=0;y<4;y++) vb.add(x,y,z,'dark_oak_log'); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) for (let y=4;y<=5;y++) vb.add(x+dx,y,z+dz,'azalea_leaves'); }
  vb.build(s);
  const sp = new Float32Array(1500*3); for (let i=0;i<1500;i++){ const th = r()*Math.PI*2, ph = Math.acos(r()), d = 300; sp[i*3] = Math.sin(ph)*Math.cos(th)*d; sp[i*3+1] = Math.cos(ph)*d; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*d; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3)); s.add(new TH.Points(sg, new TH.PointsMaterial({color:'#c8ccff', size:1.4, sizeAttenuation:false})));
  const moon = bx(s,-120,160,-80,22,22,2,'#e8e6d0',{glow:1}); moon.lookAt(0,0,0);
  const D = 260, node = (az, dist, size, col) => { const el = (1 - Math.min(1, dist)) * Math.PI/2 * .92 + .06; const p = V3(Math.cos(el)*Math.sin(az)*D, Math.sin(el)*D, -Math.cos(el)*Math.cos(az)*D); const m = new TH.Mesh(new TH.SphereGeometry(size,10,8), new TH.MeshBasicMaterial({color:col})); m.position.copy(p); s.add(m); const g = new TH.Mesh(new TH.SphereGeometry(size*2.6,10,8), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.18, blending:TH.AdditiveBlending, depthWrite:false})); g.position.copy(p); s.add(g); return m; };
  const eyries = [[.3,.35],[2.2,.6],[4.1,.5],[5.3,.8]], lines = [], labels = [], fl = [];
  eyries.forEach(([az,d],k) => {
    const e = node(az,d,2.6,'#b77dff'); if (!k) labels.push({t:'Eyrie link', p:e.position.clone().multiplyScalar(.97)});
    for (let i=0;i<6;i++){ const a2 = az + (i-2.5)*.07, d2 = d + (r()-.5)*.12; const sN = node(a2,d2,1.1, i===4&&k===1 ? '#7ce08a' : i===2&&k===2 ? '#ff6b6b' : k===3 ? '#8a8696' : '#ffffff'); lines.push(e.position.clone(), sN.position.clone()); if (k===0&&i===1) labels.push({t:'Satellite links', p:sN.position.clone().multiplyScalar(.97)}); if (k===1&&i===4) labels.push({t:'Moved to the Overworld', p:sN.position.clone().multiplyScalar(.97)}); if (k===2&&i===2) labels.push({t:'Orphaned', p:sN.position.clone().multiplyScalar(.97)}); if (k===3&&i===0) labels.push({t:'Inside an active domain', p:sN.position.clone().multiplyScalar(.97)}); if (k===0&&i===5) fl.push(sN); }
  });
  const z = node(0,0,1.6,'#ffffff'); labels.push({t:'Zenith: your position × 8', p:z.position.clone().multiplyScalar(.97)});
  labels.push({t:'Loose Tether (flickers)', p:fl[0].position.clone().multiplyScalar(.97)});
  s.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(lines), new TH.LineBasicMaterial({color:'#9b8fd8', transparent:true, opacity:.35})));
  let view = null;
  return {scene:s, cam:{mode:'look', yaw:.35, pitch:1.05, fov:70}, labels,
    init(v){ view = v; },
    act(a){ if (a === 'spy' && view){ view.cam.fov = view.cam.fov > 40 ? 22 : 70; view.cam.updateProjectionMatrix(); } },
    update(T){ fl.forEach(m => m.visible = (T*3 % 1) > .4); }};
};
SC.film_offer = () => {
  const s = new TH.Scene(); lights(s,.6,.7); atmos(s,{R:20, col:'#7cf0d8', seed:12, top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB();
  island(vb,0,0,0,9,(x,z,n,d) => { const w = wellTop(x,z,{heart:false, seed:9}); if (w !== undefined) return w; return n > .9 ? C.sculk : C.es; },9);
  vb.build(s);
  const heart = blk(s,'well_heart',0,0,0,{s:.6});
  const fs = [0,1,2].map(i => { const m = firstModel(); const a = i*2.1 + 1.2; m.position.set(Math.cos(a)*5, .5, Math.sin(a)*5); m.userData.face = Math.atan2(-m.position.x, -m.position.z); m.userData.away = m.userData.face + Math.PI*.6; m.scale.setScalar(.75); s.add(m); return m; });
  const pl = person(); pl.position.set(6,1,4); pl.rotation.y = Math.atan2(-6,-4); s.add(pl);
  const item = new TH.Group(); blk(item,'ancient_debris',0,0,0,{s:.5}); s.add(item);
  const out = itemModel('first-liquid',.08); s.add(out);
  const rip = burst(s,'#58e2c8'), rip2 = burst(s,'#58e2c8');
  return {scene:s, cam:{fov:50}, labels:[{t:'Void Well', p:V3(0,1.6,-2.6)},{t:'Ancient Debris', p:V3(), hide:true},{t:'First Liquid', p:V3(), hide:true}],
    film:{dur:20, steps:[
      [0,'The exchange with the First is the well. There is no menu and no trade screen.'],
      [2,'Throw an item in. Energy-dense things get the strongest answer; Ancient Debris is reliable.'],
      [5,'The First turn toward the well, as if considering something.'],
      [9,'Sometimes First Liquid appears; sometimes fragments, a locating item, or nothing.'],
      [14,'Patterns exist, but there is no exchange rate to learn, and nothing is ever taken from your inventory.']],
      cam(t){ return {p:kf([[0,12,9,14],[5,9,7,11],[9,5,6,10],[20,10,10,14]],t), t:kf([[0,2,1.5,1],[5,0,1,0],[9,1,2,1],[20,0,2,0]],t)}; }},
    update(T,dt,L){
      const t = this.ft, h = .9 + Math.sin(T*2)*.12 + (t>4.3&&t<6?.6:0); heart.scale.set(.6*h,.6*h,.6*h); heart.rotation.y = T*.6;
      item.visible = t > 2.6 && t < 4.3; const u = Math.max(0,Math.min(1,(t-2.6)/1.7)); item.position.set(5.5*(1-u), 2.4 + Math.sin(u*Math.PI)*3 - u*2, 3.6*(1-u)); item.rotation.set(T*3,T*2,0);
      L[1].hide = !item.visible; L[1].p.copy(item.position).add(V3(0,.8,0));
      showBurst(rip, V3(0,0,0), (t-4.3)/.9); showBurst(rip2, V3(0,.5,0), (t-9)/1);
      fs.forEach(f => { f.userData.r0 = t > 5 ? f.userData.face : f.userData.away + Math.sin(T*.3)*.2; f.userData.anim(T); });
      out.visible = t > 9; const v = Math.min(1,(t-9)/3); out.position.set(5*Math.max(0,(v-.5)*2), .6 + Math.min(1,v*2)*1.8 + (v>.5?0:0), 3.4*Math.max(0,(v-.5)*2)); out.rotation.y = T;
      L[2].hide = !out.visible; L[2].p.copy(out.position).add(V3(0,1,0));
    }};
};
SC.charge = () => {
  const s = new TH.Scene(); lights(s,.8,.8); atmos(s,{R:60, y0:4, h:20, seed:5});
  const vb = new VB();
  for (let x=-6;x<=40;x++) for (let z=-4;z<=4;z++){ vb.add(x,0,z,C.grass); vb.add(x,-1,z,C.dirt); }
  for (let x=-6;x<=104;x++) for (let z=-3;z<=3;z++){ if (hn(x,z,3) > .8) continue; vb.add(x,18,z,(x>>3)%2?C.es:C.es2); if (hn(x,1,z)>.5) vb.add(x,17,z,C.es); }
  vb.build(s);
  bx(s,0,9,0,.2,20,.2,'#ffffff',{op:.4,glow:1});
  const pl = person(); pl.position.set(4,.5,0); s.add(pl);
  const ghost = person('#b77dff'); s.add(ghost);
  const arc = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(40).fill(0).map(()=>V3())), new TH.LineBasicMaterial({color:'#c58cff'})); s.add(arc);
  const pad = new TH.Group(); for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) bx(pad,x,0,z,1,1,1,'#efe6b0'); s.add(pad);
  const fl = burst(s,'#c58cff');
  let c = 8, t0 = -9, view = null;
  const lab = {t:'', p:V3()};
  const names = {8:'Unaimed, × 8', 24:'Aimed at a star'};
  const set = k => { c = k; t0 = -1; if (view){ view.tgt.set(2*k + 2, 9, 0); view.dist = 55 + k*3; } document.querySelectorAll('[data-act=ch]').forEach(b => b.setAttribute('aria-pressed', +b.dataset.k === c)); };
  return {scene:s, cam:{target:V3(18,9,0), dist:80, el:.22, az:.5, min:15, max:200},
    labels:[{t:'Overworld · you at 1,000', p:V3(4,3.2,0)},{t:'Origin (0, 0)', p:V3(0,20,0)}, lab],
    init(v){ view = v; set(c); },
    act(a,k){ if (a === 'ch') set(+k); },
    update(T,dt){
      t0 += dt || .02; const u = Math.max(0, Math.min(1, t0/1.4)), X = 4*c;
      const pts = arc.geometry.attributes.position.array;
      for (let i=0;i<40;i++){ const q = i/39 * u; pts[i*3] = 4 + (X-4)*q; pts[i*3+1] = 1.5 + 17.5*q + Math.sin(q*Math.PI)*8; pts[i*3+2] = 0; }
      arc.geometry.attributes.position.needsUpdate = true;
      ghost.position.set(4 + (X-4)*u, 1 + 17.5*u + Math.sin(u*Math.PI)*8, 0); ghost.visible = u > 0;
      pad.position.set(X, 18.5, 0); pad.visible = u >= 1; showBurst(fl, V3(X,19.5,0), (t0-1.4)/.8);
      lab.t = `${names[c]} · arrive at End ${(1000*c).toLocaleString()}`; lab.p.set(X, 22.5, 0);
      pl.userData.walk(T,false);
    }};
};
SC.cities = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:30, seed:9});
  const vb0 = new VB(); island(vb0,0,0,0,12,C.es,14); vb0.build(s);
  const r = rng(77), V = [];
  const add = (x,y,z,c,thr) => V.push([x,y,z,c,thr]);
  const tower = (cx,cz,w,h) => { for (let y=1;y<=h;y++) for (let x=-w;x<=w;x++) for (let z=-w;z<=w;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===w || y%5===0){ const thr = .15 + (1 - y/h)*.75 + r()*.25; add(cx+x,y,cz+z, (y%5===0||e===w&&(Math.abs(x)===w&&Math.abs(z)===w)) ? C.pur2 : C.pur, thr); } } for (let x=-w-1;x<=w+1;x++) for (let z=-w-1;z<=w+1;z++) if (Math.max(Math.abs(x),Math.abs(z))===w+1) add(cx+x,h+1,cz+z,'end_stone_bricks',.1+r()*.2); };
  tower(-3,0,3,18); tower(7,-2,2,11);
  for (let x=1;x<=4;x++) add(x,9,-1,C.pur2,.3+r()*.3);
  const ship = []; for (let x=-4;x<=4;x++) for (let z=-1;z<=1;z++){ if (Math.abs(x)===4 && z) continue; ship.push([x,0,z,C.pur]); if (Math.abs(z)===1) ship.push([x,1,z,C.pur2]); } for (let y=1;y<=5;y++) ship.push([0,y,0,C.pur2]); ship.push([1,5,0,'magenta_wool']); ship.push([1,4,0,'magenta_wool']);
  let grp = null, sg = null, k = -1;
  const sh = [[-6.5,6,0],[0.5,12,0],[-3,15,3.5],[9.5,7,-2]].map(p => { const g = new TH.Group(); bx(g,0,0,0,1,1,1,C.pur); bx(g,0,0,.45,.5,.5,.12,'#e6bcd0'); g.position.set(...p); s.add(g); const sl = shelllessModel(); sl.position.set(p[0], 1, p[2] + 3); s.add(sl); return [g, sl]; });
  const pools = [[-8,.6,5],[4,.6,6],[-2,.6,-8]].map(p => tearBox(s,p[0],p[1],p[2],3,.3,3));
  const lab = {t:'', p:V3(-3,24,0)};
  const build = () => {
    if (grp) s.remove(grp); grp = new TH.Group(); const vb = new VB();
    for (const [x,y,z,c,thr] of V){ if (thr < k) continue; const crumb = thr < k + .3; vb.add(x,y,z, crumb ? (c === C.pur2 ? 'crumbled_purpur_pillar' : 'crumbled_purpur') : c); }
    if (k > .65) for (let i=0;i<40;i++){ const [x,y,z] = V[(r()*V.length)|0]; if (y < 10 && x < 0) vb.add(x+1,y,z+ (i%2?1:-1), i%3 ? 'seeped_sculk' : 'abyss_moss'); }
    vb.build(grp); s.add(grp);
    if (sg) s.remove(sg); sg = new TH.Group(); const svb = new VB(); ship.forEach(([x,y,z,c]) => svb.add(x,y,z, k > .5 ? (c === C.pur ? 'crumbled_purpur' : c === C.pur2 ? 'crumbled_purpur_pillar' : c) : c)); svb.build(sg);
    sg.position.set(-2, k > .5 ? 1.4 : 14, -14 + (k>.5?6:0)); sg.rotation.z = k > .5 ? .35 : 0; s.add(sg);
    sh.forEach(([g,sl]) => { g.visible = k < .4; sl.visible = k >= .4; });
    pools.forEach(p => p.visible = k > .5);
    lab.t = k < .2 ? 'Domain End City · dragon alive' : k < .6 ? 'Decaying · days after the kill' : 'Decaying End City';
  };
  return {scene:s, cam:{target:V3(0,8,0), dist:46, el:.3, az:.7, min:15, max:100},
    labels:[lab, {t:'Ship', p:V3(-2,20,-14)}, {t:'Shulkers', p:V3(-6.5,7.4,0)}],
    act(a,v){ if (a === 'decay'){ k = +v/100; build(); } },
    init(){ if (k < 0){ k = 0; build(); } },
    update(T){ sh.forEach(([g,sl]) => sl.userData.anim && sl.userData.anim(T)); pools.forEach(p => p.scale.y = .3 + Math.sin(T*2)*.05); }};
};
SC.spheres = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:50, seed:23});
  const vb = new VB();
  island(vb,-26,0,0,8,(x,z,n) => { const w = wellTop(x,z,{apron:false}); if (w !== undefined) return w; return n>.88 ? C.sculk : C.es; },1);
  island(vb,0,-1,0,8,C.es,2);
  island(vb,26,0,0,8,(x,z,n) => { if (n > .82) plant(vb,26+x,1,z,.93 + (n-.82)*.4); return C.es; }, 3);
  vb.build(s);
  const add = (m,x,y,z,sc=1,ry=0) => { m.position.set(x,y,z); m.scale.setScalar(sc); m.rotation.y = ry; s.add(m); return m; };
  const ms = [];
  ms.push(add(firstModel(),-30,.5,2,.7,1), add(firstModel(),-22,.5,-2,.7,-2), add(moteModel(),-24,4,4,1.5));
  ms.push(add(endermanModel('#120e18','#c58cff'),-2,-.5,3,.65,.5), add(endermanModel('#120e18','#c58cff'),4,-.5,-2,.65,2), add(crawlerModel(),-4,-.5,-3,1.2), add(mitesModel(),2,-.5,4,1.4,1));
  chorusPlant(s,1,-.5,-4,.7); chorusPlant(s,-5,-.5,2,.6);
  const df = add(drifterModel(),0,-11,0,1.3);
  const gz = [add(grazerModel(),22,6,2,.9), add(grazerModel(),29,8,-3,.9)], wy = add(wyrmModel(),26,11,0,1);
  chorusPlant(s,24,.5,4,.8); chorusPlant(s,30,.5,1,.7);
  cloudBoxes(s,30,10,9,'#d78fcf',.18,4).forEach(c => c.position.x += 26);
  ms.push(...gz, wy, df);
  return {scene:s, cam:{target:V3(0,3,0), dist:105, el:.42, az:.8, min:20, max:180},
    labels:[{t:'Sphere 1 · The Origin', p:V3(-26,10,0)},{t:'The First', p:V3(-30,5,2)},{t:'Void Motes', p:V3(-24,7,4)},{t:'Sphere 2 · The Corruption', p:V3(0,10,0)},{t:'Endermen', p:V3(4,3.5,-2)},{t:'Chorus Crawler', p:V3(-4,1.5,-3)},{t:'Void Drifter', p:V3(0,-8,0)},{t:'Sphere 3 · The Dragon Domain', p:V3(26,16,0)},{t:'Breath Grazers', p:V3(22,9,2)},{t:'Wyrm', p:V3()}],
    update(T,dt,L){
      ms.forEach(m => m.userData.anim && m.userData.anim(T));
      gz.forEach((g,i) => { g.position.y = 6 + i*2 + Math.sin(T*.8+i)*.5; g.rotation.y = T*.2 + i; });
      const a = T*.4; wy.position.set(26+Math.cos(a)*6, 11, Math.sin(a)*6); wy.lookAt(26+Math.cos(a+.2)*6, 11, Math.sin(a+.2)*6); L[9].p.copy(wy.position).add(V3(0,1.4,0));
      df.position.x = Math.sin(T*.3)*6; df.rotation.y = Math.cos(T*.3) > 0 ? Math.PI/2 : -Math.PI/2;
    }};
};
SC.eras = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:40, seed:31});
  const vb = new VB();
  island(vb,-22,0,0,7,(x,z,n) => n > .7 ? 'polished_void_slate' : 'void_slate',4); island(vb,0,0,0,7,C.es,5); island(vb,22,0,0,7,C.es,6);
  for (let y=1;y<=14;y++) for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 || y%4===0) vb.add(x,y,z, y%4===0 ? C.pur2 : C.pur); }
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.max(Math.abs(x),Math.abs(z))===3) vb.add(x,15,z,'end_stone_bricks');
  for (let y=1;y<=10;y++) for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(22+x,y,z,C.obs);
  [[19,1,2,'domain_coral_block'],[19,2,2,'domain_coral'],[25,1,-2,'domain_coral_fan'],[24,1,3,'domain_coral'],[23,4,2,'domain_coral_block'],[21,7,-2,'domain_coral_block']].forEach(([x,y,z,c]) => vb.add(x,y,z,c));
  vb.build(s);
  for (let i=0;i<4;i++){ const b = bx(s,19.5+i*.6,2+i*1.6,-1.5,.35,1.8,.35,'bone_block'); b.rotation.z = .5 - i*.3; }
  const cry = bx(s,22,12,0,1,1,1,'#ff7ad9',{glow:1});
  const frags = [], r = rng(8);
  for (let i=0;i<16;i++){ const m = bx(s,-22+(r()-.5)*7, 2+r()*10, (r()-.5)*7, .6+r()*1.6, .6+r()*1.6, .6+r()*1.6, i%3 ? 'void_slate_tiles' : 'teal_void_froglight', {op: i%3 ? .75 : .8}); m.userData.p0 = m.position.clone(); m.userData.s = r()*6; frags.push(m); }
  const arch = new TH.Mesh(new TH.TorusGeometry(4,.5,6,24,Math.PI), new TH.MeshLambertMaterial({color:'#2fa38f', transparent:true, opacity:.6})); arch.position.set(-22,1,0); s.add(arch);
  return {scene:s, cam:{target:V3(0,6,0), dist:95, el:.32, az:.75, min:20, max:160},
    labels:[{t:'The First: phased and impossible', p:V3(-22,15,0)},{t:'Purpur: heavy and stable', p:V3(0,18,0)},{t:'Dragon era: organic', p:V3(22,15,0)}],
    update(T){
      frags.forEach(m => { const ph = (T*.5 + m.userData.s) % 5; m.position.copy(m.userData.p0); m.position.y += Math.sin(T*.6+m.userData.s)*.5; m.rotation.set(T*.2+m.userData.s, T*.3, 0); if (ph < .12) m.position.x += .8; });
      arch.rotation.y = T*.25; cry.rotation.set(T, T*1.3, 0);
    }};
};

// ---------- picker scenes: behaviours, travel in the End, biomes, structures ----------
function chorusTree(){
  const g = new TH.Group(); pithTree(g, 0, .5, 0, 11); g.scale.setScalar(.6); return g;
}
function pickScene(s, defs, first, labelsN=5){
  const L = Array.from({length:labelsN}, () => ({t:'', p:V3(), hide:true}));
  let cur = null;
  const S = {scene:s, labels:L, picks:Object.entries(defs).map(([k,d]) => [k,d.name]), ft:0, playing:!RM,
    get film(){ return cur && cur.film; },
    pick(k){ const d = defs[k]; if (!d) return; for (const x of Object.values(defs)) if (x.g) x.g.visible = false; if (!d.g){ d.g = new TH.Group(); d.build(d.g); s.add(d.g); } d.g.visible = true; cur = d; S.key = k; S.ft = 0; L.forEach(l => l.hide = true);
      if (S.view){ if (d.cam){ S.view.tgt.copy(d.cam.t); S.view.dist = d.cam.d; S.view.elv = d.cam.el ?? .35; } S.view.fa = 0; }
      document.querySelectorAll(`[data-pickfor="${S.id}"] button`).forEach(b => b.setAttribute('aria-pressed', b.dataset.k === k)); },
    act(a,k){ if (a === 'pick') S.pick(k); },
    update(T,dt){ if (cur && cur.upd) cur.upd(S.ft, T, L, dt); }};
  S.first = first;
  return S;
}

SC.beh = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:24, y0:-2, h:20, seed:41});
  const base = new VB(); island(base,0,0,0,11,(x,z,n)=> { if (n > .95) plant(base,x,1,z,n); return C.es; },17); base.build(s);
  TAG = 'beh';
  const defs = {
    grazer:{name:'Grazers feeding', build(g){
      this.gz = [0,1,2].map(i => { const m = grazerModel(); g.add(m); return m; });
      this.cl = cloudBoxes(g, 40, 12, 7, '#d78fcf', .22, 3); this.cl.forEach(c => c.userData.o = c.scale.clone());
      this.puffs = Array.from({length:24}, () => spark(g,'dragon_breath','#ffb8f0',.5));
      this.pl = person(); g.add(this.pl); this.bot = itemModel('breath',.06); g.add(this.bot);
      this.lead = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); g.add(this.lead);
    }, film:{dur:18, steps:[[0,'Breath Grazers drift through the breath clouds, mouths open, filtering the air.'],[5,'A herd carries breath with it: Domain Coral grows faster near them.'],[9,'Hit one of its orbs and it pops into Breath Gel; the orb grows back while the Grazer feeds.'],[13,'Put one on a lead to keep a farm. Outside an active domain or a Heart’s zone it sickens and dies.']],
      cam:t => ({p:kf([[0,0,14,22],[9,8,9,12],[18,4,12,18]],t), t:kf([[0,0,7,0],[9,4,6,2],[18,2,5,2]],t)})},
    upd(t,T,L){ const d = defs.grazer;
      d.gz.forEach((g,i) => { const a = T*.25 + i*2.1, r = 6 + i; g.position.set(Math.cos(a)*r, 6.5 + Math.sin(T+i)*.4, Math.sin(a)*r); g.rotation.y = -a; g.userData.anim(T); if (t > 12.5 && i === 0) g.position.set(5 + Math.sin(T*.5)*.5, 5, 3); });
      d.cl.forEach(c => { let m = 1; d.gz.forEach(g => { const q = g.position.distanceTo(c.position); if (q < 4) m = Math.min(m, .4 + q/7); }); c.scale.set(c.userData.o.x*m, c.userData.o.y, c.userData.o.z*m); });
      d.puffs.forEach((p,i) => { const g = d.gz[i%3], age = ((T*.8 + i*.37) % 3)/3; const a = T*.25 + (i%3)*2.1 - age*.6, r = 6 + i%3; p.position.set(Math.cos(a)*r, 6.5 + age*.8, Math.sin(a)*r); p.scale.setScalar((1-age)*.9); p.visible = t > 4.5; });
      d.pl.position.copy(kf([[0,9,1,6],[8,9,1,6],[10,6.5,1,3.5],[18,6.5,1,3.5]],t)); d.pl.userData.walk(T, t>8&&t<10); d.pl.rotation.y = -2.3;
      d.bot.visible = t > 10.5; d.bot.position.copy(d.pl.position).add(V3(.5, t > 12 ? 1.6 : 2.2 + (t-10.5)*.2, .2)); d.bot.rotation.y = T;
      d.lead.visible = t > 13; const a = d.lead.geometry.attributes.position.array; const h = d.pl.position.clone().add(V3(.3,1.2,0)), gp = d.gz[0].position; a.set([h.x,h.y,h.z,gp.x,gp.y-.6,gp.z]); d.lead.geometry.attributes.position.needsUpdate = true;
      L[0].hide = false; L[0].t = 'Breath Grazers'; L[0].p.copy(d.gz[1].position).add(V3(0,1.6,0));
      L[1].hide = t < 4.5; L[1].t = 'Exhaled breath, denser'; L[1].p.copy(d.puffs[2].position).add(V3(0,.8,0));
      L[2].hide = t < 10.5; L[2].t = t < 13 ? 'Concentrated breath' : 'On a lead'; L[2].p.copy(d.pl.position).add(V3(0,3,0));
    }},
    wyrm:{name:'Wyrms shed, shadows follow', build(g){
      this.w = wyrmModel(); this.w.scale.setScalar(1.3); g.add(this.w);
      this.sc = Array.from({length:4}, () => { const m = itemModel('wyrm-scale',.025); g.add(m); return m; });
      this.mem = itemModel('wyrm-scale',.06); g.add(this.mem);
      this.pl = person(); g.add(this.pl); this.puff = burst(g,'#ff9ae6');
      this.sh = shadowModel(); g.add(this.sh); this.cat = catModel(); g.add(this.cat);
    }, film:{dur:20, steps:[[0,'Wyrms are wingless lesser draconics drifting through the breath at mid-height.'],[3,'Now and then they shed scales, which drift down. A Wyrm Scale crafts into Phantom Membrane, renewable without a fight.'],[8,'Get too close and it puffs breath and moves off. Hit it and it warns for a second, then bites.'],[12,'Wyrm Shadow phantoms spawn near Wyrms, never from insomnia.'],[16,'A tamed cat keeps them out of a base-sized radius.']],
      cam:t => ({p:kf([[0,-4,14,24],[8,8,14,22],[12,0,17,27],[16,2,12,20],[20,4,9,14]],t), t:kf([[0,0,6,0],[8,1,7,0],[12,0,8,0],[16,3,4,2],[20,4,3,2]],t)})},
    upd(t,T,L){ const d = defs.wyrm;
      const flee = t > 8.6 ? Math.min(1,(t-8.6)/2) : 0, a = T*.35;
      const wr = 6 + flee*2.5, wp = V3(Math.cos(a)*wr, 8 + flee*2, Math.sin(a)*wr); d.w.position.copy(wp); d.w.lookAt(Math.cos(a+.2)*wr, wp.y, Math.sin(a+.2)*wr); d.w.userData.anim(T);
      d.sc.forEach((m,i) => { const t0 = 3 + i*1.1, u = Math.min(1, Math.max(0,(t-t0)/3)); const a0 = (T0 => T0)(3 + i*1.1); m.visible = t > t0 && u < 1; m.position.set(3 + i*1.2 + Math.sin(u*9)*.5, 8 - u*7.4, -2 + i*.6); m.rotation.set(u*6, u*4, 0); });
      d.mem.visible = t > 6; d.mem.position.set(4.2, .9 + Math.sin(T*2)*.1, -1.4); d.mem.rotation.y = T;
      d.pl.position.copy(kf([[0,10,1,6],[7,10,1,6],[9,4,1,3],[20,4,1,3]],t)); d.pl.userData.walk(T, t>7&&t<9); d.pl.rotation.y = -2.2;
      showBurst(d.puff, wp, (t-8.4)/.9);
      d.sh.visible = t > 12 && t < 17.5; const b = T*1.1; d.sh.position.set(4 + Math.cos(b)*5, 4 + Math.sin(b*2)*1, 3 + Math.sin(b)*5); d.sh.lookAt(4 + Math.cos(b+.2)*5, 4, 3 + Math.sin(b+.2)*5); d.sh.userData.anim(T);
      if (t > 16) d.sh.position.y += (t-16)*3;
      d.cat.visible = t > 15.5; d.cat.position.set(5.2, .5, 3.6); d.cat.rotation.y = -1.8; d.cat.userData.anim(T);
      L[0].hide = false; L[0].t = 'Wyrm'; L[0].p.copy(wp).add(V3(0,1.8,0));
      L[1].hide = t < 6; L[1].t = 'Wyrm Scale'; L[1].p.set(4.2,2.2,-1.4);
      L[2].hide = !d.sh.visible; L[2].t = 'Wyrm Shadow'; L[2].p.copy(d.sh.position).add(V3(0,1,0));
      L[3].hide = t < 15.5; L[3].t = 'Tamed cat'; L[3].p.set(5.2,1.6,3.6);
    }},
    hollow:{name:'Saving a Hollow', build(g){
      this.h = hollowModel(); this.h.scale.setScalar(.8); g.add(this.h); this.f = firstModel(); this.f.scale.setScalar(.8); g.add(this.f);
      this.m = moteModel(); g.add(this.m); this.pl = person(); g.add(this.pl); this.fl = burst(g,'#5ff2d6'); this.h2 = hollowModel(); g.add(this.h2); this.es = itemModel('echo-shard',.06); g.add(this.es);
      const vb = new VB(); voidWell(vb,7,1,-1,{apron:false}); vb.build(g);
    }, film:{dur:22, steps:[[0,'A Hollow is a First that lost its well. It drifts one way, coming apart.'],[4,'Release Bottled Void Motes nearby: its form tightens and it slows. A short window.'],[9,'Lead it to a Void Well while the window lasts.'],[14,'It is restored to a full First. No drop: a life preserved.'],[18,'Left alone, it fades completely, and leaves an Echo Shard.']],
      cam:t => ({p:kf([[0,-6,9,16],[9,0,9,16],[16,4,9,14],[22,2,8,13]],t), t:kf([[0,-4,3,0],[9,1,3,0],[16,5,3,-1],[22,2,2,-3]],t)})},
    upd(t,T,L){ const d = defs.hollow;
      const hp = kf([[0,-9,.5,0],[4,-6,.5,0],[9,-4.5,.5,0],[13.5,6,.5,-1]],t);
      d.h.position.copy(hp); d.h.userData.amp = t > 4.5 ? .25 : 1 + t*.2; d.h.userData.anim(T); d.h.visible = t < 14;
      d.f.visible = t >= 14; d.f.position.copy(hp); d.f.userData.r0 = 1.5; d.f.userData.anim(T);
      showBurst(d.fl, hp.clone().add(V3(0,2,0)), (t-13.8)/1);
      d.m.visible = t > 4 && t < 14; d.m.position.copy(hp).add(V3(0,2.4,0)); d.m.userData.anim(T);
      d.pl.position.copy(kf([[0,-3,1,4],[4,-3,1,3],[9,-2.5,1,1.8],[13.5,5,1,1.5]],t)); d.pl.userData.walk(T, t>9&&t<13.5); d.pl.rotation.y = 1.6;
      L[0].hide = false; L[0].t = t < 14 ? 'The Hollow' : 'Restored: a First'; L[0].p.copy(hp).add(V3(0,5,0));
      L[1].hide = !d.m.visible; L[1].t = 'Bottled Void Motes'; L[1].p.copy(hp).add(V3(1.5,3.5,0));
      L[2].hide = false; L[2].t = 'Void Well'; L[2].p.set(7,2.4,-1);
      const u = Math.min(1, Math.max(0, (t-18)/3)); d.h2.visible = t >= 18 && u < 1; d.h2.position.set(1,.5,-4); d.h2.scale.setScalar(.8*(1-u)+.01); d.h2.userData.amp = 1 + u*3; d.h2.userData.anim(T);
      d.es.visible = t >= 19.5; d.es.position.set(1, 1 + Math.sin(T*2)*.15, -4); d.es.rotation.y = T;
      L[3].hide = t < 18; L[3].t = u < 1 ? 'Another Hollow, left alone' : 'An Echo Shard'; L[3].p.set(1, u < 1 ? 4.5 : 2.4, -4);
    }},
    mites:{name:'Endermites at a portal', build(g){
      const pg = new TH.Group(); blk(pg,'rift_gate',0,0,-.55,{s:1.4}); bx(pg,0,0,.16,1,1,.02,'#b77dff',{glow:1}); pg.position.set(0,1.2,0); g.add(pg);
      this.cr = Array.from({length:6}, (_,i) => { const c = bx(g,-.6+i*.25,1.2,.18,.08,.5,.02,'#1a1222'); c.rotation.z = i*.7; return c; });
      this.pl = person(); g.add(this.pl); this.fl = burst(g,'#c58cff');
      this.m = Array.from({length:7}, () => { const m = mitesModel(); m.scale.setScalar(1.4); g.add(m); return m; });
      this.eye = itemModel('eye',.06); g.add(this.eye);
    }, film:{dur:18, steps:[[0,'Endermites feed on the residue of dimensional travel.'],[3,'Every pearl through a portal draws a few more.'],[9,'A crowd at a portal is a warning: it is degrading and wants repair.'],[12,'They drop an Eye of Ender 2–5% of the time, more with Looting. Pearls, portals and Eyes make one closed loop.']],
      cam:t => ({p:kf([[0,0,6,12],[9,5,5,10],[18,3,5,9]],t), t:kf([[0,0,1.5,0],[18,1,1,1]],t)})},
    upd(t,T,L){ const d = defs.mites;
      const trips = Math.floor(Math.max(0,t-2)/2);
      const inP = t > 2 && t < 10 && ((t-2) % 2) > 1.2 && ((t-2) % 2) < 1.6;
      d.pl.visible = !inP; d.pl.position.set(0,1,2.6); d.pl.rotation.y = Math.PI; d.pl.userData.walk(T,false);
      showBurst(d.fl, V3(0,1.9,.2), t > 2 && t < 10 ? ((t-2)%2 - 1.2)/.6 : -1);
      d.m.forEach((m,i) => { m.visible = i < Math.min(7, trips*2 + 1) || t > 9; const a = T*1.2 + i*.9; m.position.set(Math.cos(a)*(1.6+i%3*.5), .5, Math.sin(a)*(1.2+i%2*.6) + .8); m.lookAt(Math.cos(a+.3)*2, .5, Math.sin(a+.3)*2); m.userData.anim(T); if (i === 0 && t > 12) { m.visible = t < 12.5; } });
      d.cr.forEach((c,i) => c.visible = t > 9 && i < (t-9)*1.5);
      d.eye.visible = t > 12.5; d.eye.position.set(1.8, .9 + Math.sin(T*2)*.12, 1.2); d.eye.rotation.y = T;
      L[0].hide = false; L[0].t = `Endermites drawn: ${Math.min(7, trips*2 + 1)}`; L[0].p.set(0,4.2,0);
      L[1].hide = t < 12.5; L[1].t = 'Eye of Ender'; L[1].p.set(1.8,2.2,1.2);
    }},
    brewer:{name:'The End Brewer', build(g){
      this.b = brewerModel(); this.b.scale.setScalar(1.6); this.b.position.set(0,.5,0); g.add(this.b);
      this.liq = this.b.children[1]; this.liq.material = this.liq.material.clone();
      this.pl = person(); this.pl.position.set(3.5,1,1.5); this.pl.rotation.y = -2; g.add(this.pl);
      this.ing = itemModel('chorus',.05); g.add(this.ing); this.clump = bx(g,0,0,0,.45,.35,.45,'#e07fc2',{glow:1}); this.pot = itemModel('potion-shifting',.06); g.add(this.pot);
      this.f = firstModel(); this.f.position.set(-4,.5,-2); this.f.scale.setScalar(.75); this.f.userData.r0 = .8; g.add(this.f);
    }, film:{dur:18, steps:[[0,'The End Brewer is a living brewing stand grown in the End Cities’ brewing rooms. No screen.'],[3,'Feed it a single ingredient. It skips the awkward-potion base entirely.'],[6,'It bubbles while it brews, and shows the potion’s effect as it goes.'],[10,'Right-click with an empty hand for a sticky potion clump, usable directly.'],[13.5,'Or bottle the clump for a potion with a longer duration. Brewers lead-link like llamas for a caravan.']],
      cam:t => ({p:kf([[0,4,5,9],[18,5,5,8]],t), t:V3(1,2,.5)})},
    upd(t,T,L){ const d = defs.brewer;
      d.b.userData.anim(T * (t > 4.5 && t < 10 ? 2.5 : 1)); d.f.userData.anim(T);
      d.liq.material.color.set(t > 4.5 ? '#b07ad0' : '#e07fc2');
      d.ing.visible = t > 3 && t < 4.6; const u = Math.min(1,Math.max(0,(t-3)/1.5)); d.ing.position.set(3 - 3*u, 2.6 + Math.sin(u*Math.PI)*1.2, 1.3 - 1.3*u); d.ing.rotation.y = T*2;
      d.clump.visible = t > 10.5 && t < 13.5; d.clump.position.set(3, 2.3, 1.4);
      d.pot.visible = t > 13.5; d.pot.position.set(3, 2.6 + Math.sin(T*2)*.1, 1.4); d.pot.rotation.y = T;
      L[0].hide = false; L[0].t = t > 4.5 && t < 10 ? 'Brewing: Shifting' : 'End Brewer'; L[0].p.set(0,4.3,0);
      L[1].hide = !(d.clump.visible || d.pot.visible); L[1].t = d.pot.visible ? 'Bottled, longer duration' : 'Sticky potion clump'; L[1].p.set(3,3.6,1.4);
    }},
    aberrant:{name:'Conversion and the hunt', build(g){
      this.fs = [0,1,2,3].map(i => { const f = firstModel(); f.scale.setScalar(.75); g.add(f); return f; });
      this.ab = endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); this.ab.scale.setScalar(.75); g.add(this.ab);
      this.fl = burst(g,'#c58cff'); this.sky = burst(g,'#e07cf5');
    }, film:{dur:20, steps:[[0,'First who settled a cleared domain live quietly at its old heart.'],[3,'Someone resummons the dragon. The domain returns over them.'],[5,'One converts, as piglins zombify: an Aberrant Enderman, with no memory of being First.'],[8,'The others gather around it in silence. They mourn.'],[13,'Then they hunt it. It is the only thing the First ever attack.']],
      cam:t => ({p:kf([[0,0,9,14],[5,3,7,11],[13,-2,7,11],[20,2,8,12]],t), t:V3(0,2.5,0)})},
    upd(t,T,L){ const d = defs.aberrant;
      const home = [[-3,0],[3,-1],[0,3],[1,-3.5]];
      d.fs.forEach((f,i) => { const [x,z] = home[i]; let p = V3(x,.5,z); if (i > 0 && t > 8){ const k = Math.min(1,(t-8)/3); p.lerp(V3(x*.5-1.5,.5,z*.5), k); } if (i > 0 && t > 13){ p.x += Math.sin(T*6+i)*.4; } f.position.copy(p); f.userData.r0 = Math.atan2(-3-p.x, 0-p.z); f.userData.anim(T); f.visible = !(i === 0 && t > 5); });
      d.ab.visible = t > 5; d.ab.position.set(-3, .5, 0); d.ab.userData.anim(T);
      if (t > 15){ const k = Math.min(1,(t-15)/1.5); d.ab.rotation.z = k*1.4; d.ab.position.y = .5 - k*.3; d.ab.visible = t < 18; } else d.ab.rotation.z = 0;
      showBurst(d.fl, V3(-3,2.4,0), (t-4.8)/.9); showBurst(d.sky, V3(0,14,0), (t-3)/1.2);
      L[0].hide = t < 5 || t > 18; L[0].t = 'Aberrant Enderman'; L[0].p.set(-3,4.3,0);
      L[1].hide = t < 8; L[1].t = t < 13 ? 'Mourning' : 'The hunt'; L[1].p.set(1,5,0);
      L[2].hide = !(t > 3 && t < 5.5); L[2].t = 'The dragon returns'; L[2].p.set(0,10,0);
    }},
    peeled:{name:'The Peeled at a well', build(g){
      const vb = new VB(); voidWell(vb,0,1,0,{apron:false}); vb.build(g);
      this.col = bx(g,0,4,0,2.6,8,2.6,'#5ff2d6',{glow:1,op:.25,add:1});
      this.p = endermanModel('#6e6a76','#e8e2ff',{h:.85}); this.p.scale.setScalar(.75); g.add(this.p);
      this.pl = person(); g.add(this.pl);
      this.fs = [0,1].map(i => { const f = firstModel(); f.scale.setScalar(.75); f.position.set(i?4:-4,.5,i?-3:-3); f.userData.r0 = i ? -.9 : .9; g.add(f); return f; });
      this.lead = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); g.add(this.lead);
      this.out = [0,1,2].map(() => { const m = itemModel('first-liquid',.05); g.add(m); return m; });
    }, film:{dur:18, steps:[[0,'The Peeled is an Enderman alone in the deep Wastes, unwinding toward First.'],[3,'Bring one alive to a First well, on a lead.'],[8,'The First gather. It steps into the well.'],[10.5,'The well supercharges: a burst of extra First Liquid for a short window.']],
      cam:t => ({p:kf([[0,-6,8,14],[8,2,8,12],[18,3,9,12]],t), t:kf([[0,-4,2,2],[8,0,2,0],[18,0,3,0]],t)})},
    upd(t,T,L){ const d = defs.peeled;
      const pp = kf([[0,-9,.5,5],[3,-9,.5,5],[8,-2.5,.5,1.5],[10,0,.5,0]],t), hp = kf([[0,-7,1,6],[3,-7,1,6],[8,-.5,1,3]],t);
      d.p.position.copy(pp); d.p.position.y -= t > 9.5 ? Math.min(1.5,(t-9.5)) : 0; d.p.visible = t < 10.6; d.p.userData.anim(T); d.p.rotation.y = .8;
      d.pl.position.copy(hp); d.pl.rotation.y = .9; d.pl.userData.walk(T, t>3&&t<8);
      d.lead.visible = t < 9.5; const a = d.lead.geometry.attributes.position.array; a.set([hp.x+.3,hp.y+1.2,hp.z,pp.x,pp.y+2,pp.z]); d.lead.geometry.attributes.position.needsUpdate = true;
      d.fs.forEach((f,i) => { if (t > 8) f.position.lerp(V3(i?2.6:-2.6,.5,-2), .02); f.userData.anim(T); });
      d.col.visible = t > 10.4; d.col.scale.set(2.6 + Math.sin(T*5)*.2, 8, 2.6 + Math.sin(T*5)*.2);
      d.out.forEach((o,i) => { o.visible = t > 11.5; const u = ((t-11.5)*.4 + i/3) % 1; o.position.set(Math.cos(i*2.1)*1.2, 2 + u*6, Math.sin(i*2.1)*1.2); o.rotation.y = T; });
      L[0].hide = !d.p.visible; L[0].t = 'The Peeled'; L[0].p.copy(pp).add(V3(0,3.6,0));
      L[1].hide = t < 10.4; L[1].t = 'Supercharged well'; L[1].p.set(0,8.6,0);
    }}
  };
  TAG = '';
  return pickScene(s, defs, 'grazer');
};

SC.intravel = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:40, y0:-4, h:24, seed:52});
  const sea = tearSea(220), ot = sea.material.map; sea.rotation.x = -Math.PI/2; sea.position.y = -8; s.add(sea);
  const wingsOn = (p, on, col='#b9c7cf') => { if (!p.userData.w){ p.userData.w = [-1,1].map(sx => { const w = bx(p,sx*.9,1.2,-.2,1.6,.06,1,col,{op:.6}); w.rotation.z = sx*.2; return w; }); } p.userData.w.forEach(w => w.visible = on); };
  const defs = {
    hop:{name:'Pearl-hopping', build(g){
      const vb = new VB(); this.isl = [[-18,0,0],[-8,1,3],[2,0,-1],[12,2,2],[22,1,0]].map(([x,y,z],i) => { island(vb,x,y,z,3.2,C.es,60+i); return V3(x,y+1,z); }); vb.build(g);
      this.pl = person(); g.add(this.pl); this.pe = itemModel('pearl',.03); g.add(this.pe); this.fl = burst(g,'#3fae8f');
    }, cam:{t:V3(2,2,0), d:44}, film:{dur:16, steps:[[0,'Domain terrain is denser than vanilla’s outer islands.'],[2,'So you can cross a gap by throwing an ender pearl to the next island.'],[10,'Pearls are renewable through Endermen. Outside domains the Wastes are sparse, and this stops working.']],
      cam:t => { const k = Math.min(3.99, Math.max(0,(t-1)/3.2)); const x = -18 + k*10; return {p:V3(x-4, 9, 16), t:V3(x+5, 1, 0)}; }},
    upd(t,T,L){ const d = defs.hop; const k = Math.max(0,(t-1)/3.2), i = Math.min(4, Math.floor(k)), f = k - i;
      const A = d.isl[Math.min(4,i)], B = d.isl[Math.min(4,i+1)];
      d.pe.visible = i < 4 && f < .6; const u = Math.min(1, f/.6); d.pe.position.set(A.x + (B.x-A.x)*u, A.y+2 + Math.sin(u*Math.PI)*5, A.z + (B.z-A.z)*u);
      d.pl.position.copy(i >= 4 ? d.isl[4] : (f < .62 ? A : B)); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T,false);
      showBurst(d.fl, (i>=4?d.isl[4]:B).clone().add(V3(0,1,0)), i < 4 ? (f-.6)/.35 : -1);
      L[0].hide = false; L[0].t = `Island ${Math.min(5,i+1)} of 5`; L[0].p.copy(d.pl.position).add(V3(0,3,0));
    }},
    ascent:{name:'Potion of Ascent', build(g){
      const vb = new VB(); island(vb,-14,0,0,5,C.es,71); island(vb,14,0,2,5,C.es,72); vb.add(12,1,1,'chain_post'); vb.build(g);
      cloudBoxes(g, 70, 26, 10, '#c9a3e0', .2, 9);
      this.pl = person(); g.add(this.pl); this.b = burst(g,'#b8d8e8');
      this.ch = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#c9c9d6'})); g.add(this.ch);
      this.pot = itemModel('potion-ascent',.06); g.add(this.pot);
    }, cam:{t:V3(0,9,0), d:46}, film:{dur:20, steps:[[0,'Below a domain’s cloud layer, Chain Posts ground any flyer. Drink a Potion of Ascent.'],[2.5,'It launches you to the cloud layer plus 40, with temporary phantom wings. Armour stays on.'],[6,'Above the clouds there is no grounding, and fall damage is off while it lasts.'],[12,'Drop below the clouds near a post and grounding returns: the chains pull you down.'],[16.5,'If Ascent ends in mid-air instead, Slow Falling carries you down.']],
      cam:t => ({p:kf([[0,-20,8,22],[6,-8,22,26],[12,8,18,24],[20,14,10,22]],t), t:kf([[0,-14,4,0],[6,-4,16,0],[12,10,10,0],[20,12,3,1]],t)})},
    upd(t,T,L){ const d = defs.ascent;
      const p = kf([[0,-14,1,0],[2,-14,1,0],[4,-12,18,0],[11,8,18,1],[13,11,8,1],[16,12,1.2,1.5],[20,12,1.2,1.5]],t);
      d.pl.position.copy(p); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T,false); wingsOn(d.pl, t > 2.5 && t < 15.8);
      d.pl.rotation.z = t > 4 && t < 13 ? -.15 : 0;
      d.pot.visible = t < 2.6; d.pot.position.set(-13.5,2.8,.3); d.pot.rotation.y = T;
      showBurst(d.b, V3(-14,2,0), (t-2)/.9);
      d.ch.visible = t > 12.5 && t < 16; const a = d.ch.geometry.attributes.position.array; a.set([12,1.4,1,p.x,p.y+1,p.z]); d.ch.geometry.attributes.position.needsUpdate = true;
      L[0].hide = false; L[0].t = t < 2.5 ? 'Drink' : t < 12 ? 'Phantom wings · above the clouds' : t < 16 ? 'Grounded by a Chain Post' : 'Landed'; L[0].p.copy(p).add(V3(0,3,0));
      L[1].hide = false; L[1].t = 'Cloud layer'; L[1].p.set(-24,11,6);
    }},
    drifter:{name:'Riding a Drifter', build(g){
      const vb = new VB(); island(vb,-20,0,0,4,C.es,81); island(vb,20,1,-4,4,C.es,82); vb.build(g);
      this.d = drifterModel(); this.d.scale.setScalar(1.6); g.add(this.d); this.pl = person(); g.add(this.pl);
      this.st = itemModel('chorus',.05); g.add(this.st); // the Chorus Fruit on a Stick (its fruit)
      this.g2 = grazerModel(); this.g2.scale.setScalar(.6); g.add(this.g2);
      this.lead = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); g.add(this.lead);
    }, cam:{t:V3(0,-5,0), d:50}, film:{dur:20, steps:[[0,'Grounded, with no elytra? The void-tear ocean is a road.'],[2,'Mount a large Void Drifter. Riding it never triggers the transport to the Overworld.'],[6,'Steer it with the keys like a horse; a Chorus Fruit on a Stick gives it a burst.'],[11,'Anything leashed comes along. Drifters drift on currents, in natural lanes between islands.'],[16,'It works inside domains and across the Wastes alike.']],
      cam:t => { const x = -18 + Math.min(1,Math.max(0,(t-2)/14))*36; return {p:V3(x-10, 2, 16), t:V3(x+4, -6, 0)}; }},
    upd(t,T,L){ const d = defs.drifter; const u = Math.min(1,Math.max(0,(t-2)/14)), x = -18 + u*36, z = Math.sin(u*Math.PI)*6 - u*3;
      d.d.position.set(x, -7.4, z); d.d.rotation.y = Math.PI/2 - Math.cos(u*Math.PI)*.3; d.d.userData.anim(T);
      if (t < 2) d.pl.position.copy(kf([[0,-20,1,0],[1.5,-18,-6.2,0]],t)); else d.pl.position.set(x, -6.6, z);
      if (t > 17) d.pl.position.copy(kf([[17,18,-6.6,-3],[18.5,19,2,-4],[20,20,2,-4]],t));
      d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T,false);
      d.st.visible = t > 5.5 && t < 17; d.st.position.copy(d.pl.position).add(V3(.6,1.3,.3)); d.st.rotation.x = .6;
      d.g2.visible = t > 10; d.g2.position.set(x-4, -5, z+1.5 + Math.sin(T)*.3); d.g2.rotation.y = Math.PI/2; d.g2.userData.anim(T);
      d.lead.visible = d.g2.visible; const a = d.lead.geometry.attributes.position.array, h = d.pl.position; a.set([h.x,h.y+1.2,h.z,x-4,-5.4,z+1.5]); d.lead.geometry.attributes.position.needsUpdate = true;
      L[0].hide = t < 2; L[0].t = 'Large Void Drifter'; L[0].p.set(x,-4,z);
      L[1].hide = !d.st.visible; L[1].t = 'Chorus Fruit on a Stick'; L[1].p.copy(d.st.position).add(V3(0,1.6,0));
    }},
    chorus:{name:'Stabilised Chorus', build(g){
      const vb = new VB(); island(vb,-8,0,0,5,C.es,91); island(vb,9,2,-3,4,C.es,92); island(vb,0,-3,9,3,C.es,93); vb.build(g);
      chorusPlant(g,-10,.5,-2,.7);
      this.pl = person(); g.add(this.pl); this.gh = [0,1,2,3].map(() => { const p = person('#8a6e9a'); const gm = {}; p.traverse(c => { if (c.isMesh){ const k = c.material.uuid; c.material = gm[k] || (gm[k] = c.material.clone()); c.material.transparent = true; c.material.opacity = .35; } }); g.add(p); return p; });
      this.f1 = itemModel('chorus',.06); this.f2 = itemModel('stabilised-chorus',.06); g.add(this.f1, this.f2); this.b1 = burst(g,'#c8a8d8'); this.b2 = burst(g,'#c8a8d8');
    }, cam:{t:V3(0,2,0), d:40}, film:{dur:18, steps:[[0,'Wild chorus fruit throws you somewhere random nearby: a gamble in a world full of drops.'],[7,'Stabilised Chorus grows only inside active domains, symmetric and settled.'],[9,'Its fruit teleports you with intent: to the nearest safe surface in range.'],[14,'The stability is environmental. Its seeds grow ordinary chorus outside a domain.']],
      cam:t => ({p:kf([[0,-10,10,18],[9,0,12,20],[18,6,10,18]],t), t:kf([[0,-6,1,0],[9,0,1,0],[18,6,2,-2]],t)})},
    upd(t,T,L){ const d = defs.chorus;
      const r = rng(Math.floor(T*1.4));
      d.gh.forEach((p,i) => { p.visible = t > 2 && t < 7; p.position.set(-8 + (r()-.5)*14, (r()>.5? 1 : -1), (r()-.5)*14); p.rotation.y = r()*6; });
      d.pl.position.copy(t < 10 ? V3(-7,1,1) : V3(9,3,-3)); d.pl.rotation.y = .8; d.pl.userData.walk(T,false);
      d.f1.visible = t > 1 && t < 2.2; d.f1.position.set(-6.4,2.6,1.3); d.f2.visible = t > 8.5 && t < 10; d.f2.position.set(-6.4,2.6,1.3); d.f1.rotation.y = d.f2.rotation.y = T;
      showBurst(d.b1, V3(-7,2,1), (t-2)/.8); showBurst(d.b2, V3(9,4,-3), (t-10)/.8);
      L[0].hide = !(t > 2 && t < 7); L[0].t = 'Wild chorus: anywhere'; L[0].p.set(-8,5,0);
      L[1].hide = t < 10; L[1].t = 'Stabilised: the nearest safe surface'; L[1].p.set(9,6,-3);
    }},
    eye:{name:'Following a Drifting Eye', build(g){
      const vb = new VB(); [[-24,0,4,4],[-10,-1,-3,3],[4,1,3,3.5],[18,0,-4,3]].forEach(([x,y,z,r],i) => island(vb,x,y,z,r,C.es,101+i));
      island(vb,34,2,0,6,(x,z) => { const w = wellTop(x,z,{seed:110}); return w !== undefined ? w : C.es; },110);
      vb.build(g);
      this.e = itemModel('drifting-eye',.06); g.add(this.e); this.pl = person(); g.add(this.pl); this.m = moteModel(); this.m.position.set(28,4,4); this.m.scale.setScalar(2); g.add(this.m);
    }, cam:{t:V3(5,3,0), d:62}, film:{dur:20, steps:[[0,'A Drifting Ender Eye comes from a Domain End City vault.'],[2,'Release it and it doesn’t shatter. It drifts toward the nearest First well, slowly enough to follow.'],[9,'In the Wastes you read the world too: Void Motes gather near First territory.'],[15,'The well is the First’s way into the Lattice: step into its liquid and it carries you on, toward the way you face.']],
      cam:t => { const x = -24 + Math.min(1,t/16)*52; return {p:V3(x-8, 10, 22), t:V3(x+8, 3, 0)}; }},
    upd(t,T,L){ const d = defs.eye; const u = Math.min(1, t/16), x = -24 + u*56;
      d.e.position.set(x+2, 4 + Math.sin(T*1.5)*.4, Math.sin(u*9)*1.5); d.e.rotation.y = T;
      const isl = [[-24,0,4],[-10,-1,-3],[4,1,3],[18,0,-4],[31,2,0]], k = Math.min(4, Math.floor(u*4.6)); const [ix,iy,iz] = isl[k]; d.pl.position.set(ix,iy+1,iz); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T,false);
      d.m.userData.anim(T);
      L[0].hide = false; L[0].t = 'Drifting Ender Eye'; L[0].p.copy(d.e.position).add(V3(0,1.4,0));
      L[1].hide = t < 13; L[1].t = 'A First well'; L[1].p.set(34,7,0);
    }},
    wing:{name:'Dragonwing Elytra', build(g){
      const vb = new VB(); island(vb,-12,0,0,5,C.es,121); island(vb,12,0,-2,5,C.es,122); [[-10,2],[0,-6],[10,0]].forEach(([x,z]) => vb.add(x,1-(x===0?6:0),z,'chain_post')); island(vb,0,-6,-6,2,C.es,123); vb.build(g);
      cloudBoxes(g, 50, 24, 12, '#c9a3e0', .18, 11);
      this.pl = person(); g.add(this.pl);
      this.ch = [0,1,2].map(() => { const l = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#c9c9d6'})); g.add(l); return l; });
    }, cam:{t:V3(0,4,0), d:44}, film:{dur:16, steps:[[0,'Dragon Wings from a kill, combined with an elytra, make the Dragonwing Elytra.'],[3,'Chain Posts reach for it and fall slack: grounding ignores it.'],[9,'But inside an active domain it burns durability several times faster.'],[13,'Only wing membrane or Dragon Scales repair it.']],
      cam:t => { const x = -14 + t*1.8; return {p:V3(x-8, 9, 16), t:V3(x+4, 5, 0)}; }},
    upd(t,T,L){ const d = defs.wing; const x = -14 + t*1.8, y = 7 + Math.sin(t*.8);
      d.pl.position.set(x, y, 0); d.pl.rotation.set(0, Math.PI/2, -.2); wingsOn(d.pl, true, '#3e2e4c');
      [[-10,1.4,2],[0,-4.6,-6],[10,1.4,0]].forEach(([px,py,pz],i) => { const l = d.ch[i], q = Math.abs(x - px), on = q < 7; l.visible = on; const reach = on ? Math.max(0, 1 - q/7) : 0, slack = Math.min(1, reach*1.4); const a = l.geometry.attributes.position.array; a.set([px,py,pz, px + (x-px)*slack*.6, py + (y-py)*slack*.6 - (1-slack)*2, pz*(1-slack*.6)]); l.geometry.attributes.position.needsUpdate = true; });
      L[0].hide = false; L[0].t = `Dragonwing Elytra · durability ${Math.max(0, Math.round(100 - t*5.5))}%`; L[0].p.set(x, y+2.6, 0);
    }}
  };
  const S = pickScene(s, defs, 'hop');
  const u0 = S.update; S.update = function(T,dt){ ot.offset.set(T*.004, T*.002); u0.call(S,T,dt); };
  return S;
};

SC.biome = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:30, y0:-6, h:24, seed:61});
  const sea = tearSea(200), ot = sea.material.map; sea.rotation.x = -Math.PI/2; sea.position.y = -14; s.add(sea);
  const defs = {
    grove:{name:'Chorus Grove', cam:{t:V3(0,4,0), d:38}, build(g){ const vb = new VB(), r = rng(3); island(vb,0,0,0,11,(x,z,n,d) => { if (n > .55 && d > 3) vb.add(x,1,z, n > .8 ? 'grove_sprout' : 'chorus_litter'); return n > .85 ? 'chorus_loam' : C.es; },1); vb.build(g); for (let i=0;i<16;i++){ const a = r()*6.28, d = 2 + r()*8; chorusPlant(g, Math.round(Math.cos(a)*d), .5, Math.round(Math.sin(a)*d), 1); } pithTree(g,0,1,0,13); pithTree(g,-6,1,5,8); cloudBoxes(g, 25, 10, 6, '#c8a8d8', .14, 4); },
      upd(t,T,L){ L[0].hide = false; L[0].t = 'Chorus Grove · inside domains, dense growth, low visibility'; L[0].p.set(0,12,0); L[1].hide = false; L[1].t = 'Stabilised near the Roost'; L[1].p.set(0,8.5,0); }},
    margin:{name:'First Margin', cam:{t:V3(0,2,0), d:34}, build(g){ const vb = new VB(); island(vb,0,0,0,10,(x,z,n,d) => { const w = wellTop(x,z,{seed:2}); if (w !== undefined) return w; return n > .8 ? 'worn_end_stone' : C.es; },2); for (const [x,z] of [[2,2],[-2,-2]]) vb.add(x,1,z,'end_stone_brick_wall'); vb.build(g); chorusPlant(g,-6,.5,-3,.7); chorusPlant(g,5,.5,-6,.6); this.f = firstModel(); this.f.position.set(6,.5,2); this.f.scale.setScalar(.7); this.f.userData.r0 = -2; g.add(this.f); },
      upd(t,T,L){ this.f.userData.anim(T); L[0].hide = false; L[0].t = 'First Margin · domain edges'; L[0].p.set(0,9,0); L[1].hide = false; L[1].t = 'A well decaying to void tears'; L[1].p.set(0,2,0); L[2].hide = false; L[2].t = 'The First, venturing in after a clearance'; L[2].p.set(6,5,2); }},
    wastes:{name:'End Wastes', cam:{t:V3(0,0,0), d:60}, build(g){ const vb = new VB(), r = rng(8); for (let i=0;i<7;i++){ const a = r()*6.28, d = 6 + r()*20; island(vb, Math.round(Math.cos(a)*d), Math.round((r()-.5)*8), Math.round(Math.sin(a)*d), 2 + r()*3, C.es, 30+i); } island(vb,0,0,0,5,C.es,9); for (let y=1;y<=6;y++) for (let x=-1;x<=1;x++) if (y < 6 - Math.abs(x)*3) vb.add(x,y,0, y === 5 ? 'chiseled_end_stone_bricks' : 'worn_end_stone'); vb.add(0,6,0,'end_rod'); vb.build(g); },
      upd(t,T,L){ L[0].hide = false; L[0].t = 'End Wastes · sparse islands over the void-tear ocean'; L[0].p.set(0,12,0); L[1].hide = false; L[1].t = 'A Decaying City’s stump'; L[1].p.set(0,7,0); }},
    kelp:{name:'Void Kelp Forest', cam:{t:V3(0,-6,0), d:44}, build(g){ const vb = new VB(), r = rng(4); [[0,0,0,7],[14,-2,-6,5],[-13,1,5,5]].forEach(([x,y,z,rad],i) => { island(vb,x,y,z,rad,(a,b,n) => n > .9 ? 'tendril_mat' : C.es,40+i); for (let k=0;k<18;k++){ const dx = Math.round((r()-.5)*rad*1.6), dz = Math.round((r()-.5)*rad*1.6), len = 6 + (r()*12|0); for (let q=1;q<=len;q++) vb.add(x+dx, y-3-q, z+dz, 'void_tendril'); } }); vb.build(g); this.d = [0,1,2].map(() => { const m = drifterModel(); g.add(m); return m; }); },
      upd(t,T,L){ this.d.forEach((m,i) => { const a = T*.2 + i*2; m.position.set(Math.cos(a)*(8+i*3), -10 + i*1.5, Math.sin(a)*(8+i*3)); m.lookAt(Math.cos(a+.1)*(8+i*3), m.position.y, Math.sin(a+.1)*(8+i*3)); m.userData.anim(T); }); L[0].hide = false; L[0].t = 'Void Kelp Forest · deep Wastes'; L[0].p.set(0,4,0); L[1].hide = false; L[1].t = 'Void Drifters among the tendrils'; L[1].p.copy(this.d[0].position).add(V3(0,2,0)); }},
    crystal:{name:'Crystal Shelf', cam:{t:V3(0,4,0), d:36}, build(g){ const vb = new VB(), r = rng(6); island(vb,0,0,0,9,C.es,5); for (let i=0;i<9;i++){ const x = Math.round((r()-.5)*12), z = Math.round((r()-.5)*12), h = 3 + (r()*7|0), lean = r()>.5?1:-1; for (let k=1;k<=h;k++) vb.add(x + (k>h/2?lean:0), k, z, k === h ? 'shelf_crystal_cluster' : 'shelf_crystal'); } vb.build(g); this.fl = Array.from({length:10}, (_,i) => { const m = bx(g, (r()-.5)*10, 4 + r()*4, (r()-.5)*10, .8, .8, .8, i%3 ? 'suspended_end_stone' : 'drift_crystal'); m.userData.y = m.position.y; return m; }); },
      upd(t,T,L){ this.fl.forEach((m,i) => { m.position.y = m.userData.y + Math.sin(T*.6+i)*1.2; m.rotation.set(T*.2+i, T*.3, 0); }); L[0].hide = false; L[0].t = 'Crystal Shelf · outer Wastes'; L[0].p.set(0,12,0); L[1].hide = false; L[1].t = 'A low-gravity pocket'; L[1].p.copy(this.fl[0].position).add(V3(0,1.5,0)); }},
    inverted:{name:'Inverted Shelf', cam:{t:V3(0,-3,0), d:62}, build(g){ const vb = new VB(), r = rng(11); const R = 13;
      for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const q = Math.hypot(x,z) + hn(x,z,4)*1.5; if (q >= R) continue; vb.add(x,14,z,C.es); vb.add(x,13,z,C.es2); for (let t=0;t<3;t++) if (q < R - 3 - t*3) for (let k=0;k<4;k++) vb.add(x,12-t*4-k,z,k%4==3?C.es2:C.es); }
      [[-5,-2,3,24],[4,3,2.5,20],[1,-6,2,15],[-2,6,2,13],[8,-4,1.5,10]].forEach(([sx,sz,rad,len]) => { const sq = Math.hypot(sx,sz) + hn(sx,sz,4)*1.5, top = sq < 4 ? 1 : sq < 7 ? 5 : 9; let y = top; for (let tier=0; y > top-len; tier++){ const rr = Math.max(.5, rad*(1 - tier*3/len)); const shelf = tier%3==2 && rr > 1; for (let k=0;k<3 && y > top-len;k++,y--) for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ const d = Math.hypot(x,z); if (d <= rr || (shelf && k==2 && d <= rr+2)) vb.add(sx+x,y,sz+z,C.es); } } vb.add(sx,y,sz,'upfall_crystal'); vb.add(sx,y-1,sz,'upfall_cluster'); });
      for (let i=0;i<14;i++){ const a = r()*6.28, d = 2 + r()*8, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d), len = 2 + (r()*6|0), q = Math.hypot(x,z) + hn(x,z,4)*1.5, y0 = q < 4 ? 1 : q < 7 ? 5 : 9; for (let k=1;k<=len;k++) vb.add(x,y0-k,z,k==len?'upfall_cluster':'driftvine_plant'); }
      vb.build(g); },
      upd(t,T,L){ L[0].hide = false; L[0].t = 'Inverted Shelf · rare, far out past the domains'; L[0].p.set(0,18,0); L[1].hide = false; L[1].t = 'Stepped spires to needles, End Rod lanterns at the tips'; L[1].p.set(-5,-22,-2); }}
  };
  const S = pickScene(s, defs, 'grove'); S.cam = {target:V3(0,4,0), dist:38, el:.35, az:.6, min:10, max:120};
  const u0 = S.update; S.update = function(T,dt){ ot.offset.set(T*.004, T*.002); if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], 0, T, S.labels); };
  delete S.film; Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

SC.struct = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-2, h:18, n:120, seed:71});
  const defs = {
    satellite:{name:'Satellite (Threshold Stronghold)', cam:{t:V3(0,2,0), d:34}, build(g){ const vb = new VB();
      for (let x=-12;x<=12;x++) for (let z=-4;z<=4;z++){ vb.add(x,0,z,hn(x,z,1)>.5?'stone_bricks':'polished_andesite'); const e = Math.abs(z)===4 || Math.abs(x)===12 || (x%6===0 && Math.abs(z)>1); if (e && z < 4) for (let y=1;y<=4;y++) vb.add(x,y,z, y===4 ? C.pur2 : (hn(x,y,z)>.6?C.es2:C.es)); }
      for (let x=7;x<=10;x++) for (let y=1;y<=4;y++) if (x===7||x===10||y===4) vb.add(x,y,-3,C.pur);
      blk(g,'guarded_vault',8.5,2.5,-3,{s:2});
      for (const [x,z] of [[-10,0],[-9,0],[-10,1],[-9,1]]) vb.add(x,1,z,C.frame); vb.build(g);
      this.k = keeperModel(); this.k.position.set(-2,.5,0); this.k.scale.setScalar(.8); g.add(this.k);
      [[-10,0],[-9,0],[-10,1]].forEach(([x,z]) => { const e = itemModel('eye',.025); e.position.set(x,1.7,z); g.add(e); });
      this.ch = itemModel('chart',.06); this.ch.position.set(8.5,2.5,-1.5); g.add(this.ch); },
      upd(T,L){ this.k.userData.anim(T); this.ch.rotation.y = T; L[0].hide = false; L[0].t = 'Keeper chamber: the Threshold Keeper'; L[0].p.set(-2,5,0); L[1].hide = false; L[1].t = 'Dragon-motif vault: Cluster Chart'; L[1].p.set(8.5,5.5,-3); L[2].hide = false; L[2].t = '2×2 frame, 2–4 Eyes'; L[2].p.set(-9.5,3,.5); }},
    portalroom:{name:'Stronghold portal room', cam:{t:V3(0,2,0), d:28}, build(g){ const vb = new VB();
      for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ vb.add(x,0,z, hn(x,z,2)>.7?'mossy_stone_bricks':C.brick); if (Math.abs(x)===7 || z===-7) for (let y=1;y<=5;y++) vb.add(x,y,z, hn(x,y,z)>.6?C.brick2:C.brick); }
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 && Math.abs(x)!==Math.abs(z)) vb.add(x,1,z,C.frame); else if (e<2) vb.add(x,.7,z,'#1c0f3a',{glow:1}); if (e===2) vb.add(x,.6,z,C.brick2); }
      for (let x=-1;x<=1;x++) vb.add(x,0,6,'lava'); for (let x=-2;x<=2;x++) for (let k=0;k<3;k++) vb.add(x,1+k,-6+k,C.brick2);
      vb.add(4,1,3,C.brick2); vb.build(g);
      this.p = itemModel('portal',.05); this.p.position.set(4,2.4,3); g.add(this.p); },
      upd(T,L){ this.p.rotation.y = T; L[0].hide = false; L[0].t = 'End frame: straight to the Eyrie'; L[0].p.set(0,3,0); L[1].hide = false; L[1].t = 'A loose portal pair'; L[1].p.set(4,4,3); }},
    eyrie:{name:'Eyrie, perch and vault', cam:{t:V3(0,0,0), d:44}, build(g){ const vb = new VB();
      island(vb,0,0,0,11,(x,z,n,d) => { if (d >= 2.5 && n > .92) plant(vb,x,1,z,n); return d < 2.5 ? null : C.es; },21);
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const d = Math.hypot(x,z); if (d<2.5){ vb.add(x,0,z,'bedrock'); if (d<1.2) for (let y=1;y<=2;y++) vb.add(x,y,z,'bedrock'); } }
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) for (let y=-4;y<=-2;y++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2||y===-4) vb.add(x,y,z, y === -4 ? 'polished_void_slate' : 'void_slate_bricks'); }
      for (let i=0;i<6;i++){ const a = i/6*6.28, px = Math.round(Math.cos(a)*7), pz = Math.round(Math.sin(a)*7), h = 7+(i%3)*2; for (let y=1;y<=h;y++) vb.add(px,y,pz,C.obs); vb.add(px+1,h,pz,C.pur); vb.add(px-1,h,pz,C.pur); vb.add(px,h,pz+1,C.pur); vb.add(px,h,pz-1,C.pur); }
      vb.build(g);
      this.h = itemModel('dragon-heart',.07); this.h.position.set(0,3.6,0); g.add(this.h);
      this.v = bx(g,0,-3,0,1.2,1.2,1.2,'eyrie_vault'); this.vg = bx(g,0,-3,0,2,2,2,'#ffe9a0',{glow:1,op:.2,add:1});
      this.c = [0,1,2,3,4,5].map(i => { const a = i/6*6.28, h = 7+(i%3)*2; return bx(g, Math.round(Math.cos(a)*7), h+2, Math.round(Math.sin(a)*7), .8,.8,.8,'#ff7ad9',{glow:1}); }); },
      upd(T,L){ this.h.rotation.y = T; this.c.forEach((m,i) => m.rotation.set(T+i,T*1.3,0)); this.vg.scale.setScalar(1 + Math.sin(T*2)*.1); L[0].hide = false; L[0].t = 'The perch: the Heart stays on the pedestal'; L[0].p.set(0,5.4,0); L[1].hide = false; L[1].t = 'Eyrie Vault (now in the Spire’s pod): opens once per player'; L[1].p.set(0,-1,2.5); L[2].hide = false; L[2].t = 'Pillar-top cradles under the crystals'; L[2].p.copy(this.c[0].position).add(V3(0,1.4,0)); }},
    arrival:{name:'Arrival room', cam:{t:V3(0,1,0), d:32}, build(g){ const vb = new VB();
      island(vb,0,0,0,8,C.es,31);
      for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===4 && !(z===4 && Math.abs(x)<2)) for (let y=1;y<=4;y++) vb.add(x,y,z, y===4?C.pur2:C.pur); }
      for (const [x,z] of [[-1,-1],[0,-1],[-1,0],[0,0]]) vb.add(x,.6,z,'threshold_frame');
      vb.add(2,1,-3,'crumbled_purpur'); vb.add(3,1,-3,'crumbled_purpur_slab'); vb.add(2,2,-3,'crumbled_purpur_pillar');
      vb.build(g);
      const p = new TH.Group(); blk(p,'rift_gate',0,0,0,{s:1.2}); bx(p,0,0,.61,.8,.8,.02,'#b77dff',{glow:1}); p.position.set(-2.5,1.1,-3.4); g.add(p); },
      upd(T,L){ L[0].hide = false; L[0].t = 'Return frame home'; L[0].p.set(-.5,2,-.5); L[1].hide = false; L[1].t = 'Rift Gate half: chained until a Threshold Key'; L[1].p.set(-2.5,3.4,-3.4); L[2].hide = false; L[2].t = 'A broken frame: portals can be moved'; L[2].p.set(2.5,3.2,-3); }},
    hub:{name:'First well', cam:{t:V3(0,2,0), d:30}, build(g){ const vb = new VB();
      island(vb,0,0,0,9,(x,z) => { const w = wellTop(x,z,{seed:41, old:true}); return w !== undefined ? w : C.es; },41);
      for (const [x,z] of [[-6,2],[5,-5],[6,4]]) for (let y=1;y<=2+(x>0?1:0);y++) vb.add(x,y,z, y%2 ? C.obs : C.pur);
      vb.build(g);
      this.p = person(); g.add(this.p);
      this.m = moteModel(); this.m.position.set(5,3,4); this.m.scale.setScalar(2); g.add(this.m); },
      upd(T,L){ const u = (T*.18) % 1; this.p.position.set(-1 + u*1.2, 1 - Math.max(0, (u-.45)*2.2), 0); this.p.visible = u < .9; this.p.rotation.y = Math.PI/2; this.m.userData.anim(T);
        L[0].hide = false; L[0].t = u < .45 ? 'Step into a full well' : 'Sinking: crouch or step out to stay'; L[0].p.set(0,4.5,0); L[1].hide = false; L[1].t = 'First Liquid: the way into the Lattice'; L[1].p.set(2,1.2,2.5); L[2].hide = false; L[2].t = 'Cairns of the First'; L[2].p.set(5,4.6,-5); }},
    altar:{name:'XP Altar', cam:{t:V3(0,2,0), d:22}, build(g){ const vb = new VB();
      island(vb,0,0,0,7,(x,z,n) => n>.6 ? C.sculk : C.es,51);
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ vb.add(x,1,z, Math.max(Math.abs(x),Math.abs(z)) === 2 ? 'deepslate_tiles' : 'polished_deepslate'); if (Math.max(Math.abs(x),Math.abs(z))<2) vb.add(x,2,z, x || z ? 'deepslate_bricks' : 'polished_deepslate'); } vb.add(0,3,0,'xp_altar');
      vb.build(g);
      this.bp = itemModel('broken-portal',.06); g.add(this.bp); this.orbs = Array.from({length:12}, () => bx(g,0,0,0,.25,.25,.25,'#c6ff6a',{glow:1})); },
      upd(T,L){ const k = (T*.15) % 1; this.bp.position.set(0,5 + Math.sin(T)*.2,0); this.bp.rotation.y = T*.6; this.orbs.forEach((o,i) => { const u = ((T*.4 + i/12) % 1), a = i*2.4; o.position.set(Math.cos(a)*(5*(1-u)), 1 + u*4, Math.sin(a)*(5*(1-u))); }); L[0].hide = false; L[0].t = 'XP Altar · burns nearby sculk as fuel'; L[0].p.set(0,4,0); L[1].hide = false; L[1].t = 'A Broken Rift Gate, being repaired'; L[1].p.set(0,6.6,0); }},
    relay:{name:'Ender Relay', cam:{t:V3(0,2,0), d:18}, build(g){ const vb = new VB();
      island(vb,0,0,0,6,C.es,61);
      for (let y=1;y<=3;y++) vb.add(0,y,0,C.pur); vb.add(0,4,0,'ender_relay'); for (const [x,z] of [[1,0],[-1,0],[0,1],[0,-1]]) vb.add(x,1,z,C.pur2);
      vb.build(g); this.pl = person(); this.pl.position.set(2.5,1,1.5); this.pl.rotation.y = -2.1; g.add(this.pl);
      this.it = [itemModel('dragon-scale',.05), itemModel('breath',.05), itemModel('first-liquid',.05)]; this.it.forEach(i => g.add(i)); },
      upd(T,L){ const ph = (T*.3) % 3, k = Math.floor(ph), u = ph - k; this.it.forEach((it,i) => { it.visible = i === k; const a = V3(2.5,2.6,1.5), b = V3(0,4.8,0); it.position.lerpVectors(u < .5 ? a : b, u < .5 ? b : a, (u%.5)*2); it.rotation.y = T*2; }); this.pl.scale.y = u < .5 ? .85 : 1; this.pl.userData.walk(T,false); L[0].hide = false; L[0].t = u < .5 ? 'Crouch + right-click: deposit' : 'Right-click: take the latest back'; L[0].p.set(0,6.4,0); L[1].hide = false; L[1].t = 'In a domain, one shared pool of 27 stacks'; L[1].p.set(0,-1,4); }},
    dead:{name:'The Dead Lattice', cam:{t:V3(0,3,0), d:30}, build(g){ const vb = new VB();
      for (let x=-6;x<=6;x++) for (let z=-6;z<=6;z++) if (Math.hypot(x,z) < 6.5) vb.add(x,0,z, hn(x,z,3) > .6 ? 'deepslate_bricks' : 'deepslate_tiles');
      for (let y=1;y<=7;y++){ vb.add(-3,y,0,'reinforced_deepslate'); vb.add(3,y,0,'reinforced_deepslate'); } for (let x=-3;x<=3;x++) vb.add(x,8,0,'reinforced_deepslate');
      for (let x=-2;x<=2;x++) for (let y=1;y<=7;y++) vb.add(x,y,0,'#1f6d73',{glow:1});
      const r = rng(4); for (let i=0;i<14;i++) vb.add(Math.round((r()-.5)*24), Math.round(r()*10)-2, Math.round((r()-.5)*24), 'cobbled_deepslate');
      vb.build(g); this.p = itemModel('potion-phase',.06); this.p.position.set(4,1.6,3); g.add(this.p); },
      upd(T,L){ this.p.rotation.y = T*.5; L[0].hide = false; L[0].t = 'The Ancient City’s portal home, half-working'; L[0].p.set(0,9.6,0); L[1].hide = false; L[1].t = 'Rarely, a ready Potion of Dimensional Phase'; L[1].p.set(4,3,3); L[2].hide = false; L[2].t = 'No constellations, no Eye: a dead end'; L[2].p.set(-6,6,-6); }},
    anchor:{name:'End Respawn Anchor', cam:{t:V3(0,.5,0), d:17}, build(g){ const vb = new VB(); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) vb.add(x,-1,z, hn(x,z,1)>.6 ? C.sculk : 'void_slate'); vb.build(g);
      const b = new TH.Group(); blk(b,'end_respawn_anchor',0,0,0,{s:1.6}); this.fc = [0,1,2,3].map(i => bx(b,-.55+i*.37,.85,0,.25,.1,.25,'#2fa38f',{glow:1})); this.core = bx(b,0,0,.83,.6,.6,.02,'#2fa38f',{glow:1}); b.position.y = .3; g.add(b);
      this.fuel = [0,1,2].map(() => bx(g,0,0,0,.4,.4,.4,C.sculk)); },
      upd(T,L){ const ch = Math.floor(T*.5) % 5; this.fc.forEach((f,i) => f.visible = i < ch); this.core.scale.setScalar(.4 + ch*.15); this.fuel.forEach((f,i) => { const u = ((T*.5) % 1); f.visible = ch < 4 && i === 0; f.position.set(2.5*(1-u), .3 + Math.sin(u*Math.PI), 1.5*(1-u)); }); L[0].hide = false; L[0].t = `Charges: ${ch} of 4`; L[0].p.set(0,1.9,0); L[1].hide = false; L[1].t = 'Fuel: sculk, raw XP, or Bottled Void Motes'; L[1].p.set(2.5,1.6,1.5); }}
  };
  const S = pickScene(s, defs, 'satellite'); S.cam = {target:V3(0,2,0), dist:30, el:.4, az:.7, min:6, max:120};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// ---------- ecosystem additions (2026-12-15 plan): scenes ----------
const lab = (L,i,t,x,y,z) => { L[i].hide = false; L[i].t = t; if (x && x.isVector3) L[i].p.copy(x); else L[i].p.set(x,y,z); };
// a large chorus tree: the mod's pith tree (ChorusTreeFeature), base block at y
function bigChorus(g, x, y, z, h=9, type){ return pithTree(g, x, y, z, h, {type}); }
function bloomObj(g, x, y, z){
  const b = new TH.Group(); b.position.set(x,y,z); g.add(b);
  const bud = blk(b,'breathbloom',0,.5,0); // the real (closed) Breathbloom; its open model isn't in the kit, so the petals stay drawn
  const pet = [0,1,2,3].map(i => { const p = new TH.Group(); p.position.y = .55; p.rotation.y = i*Math.PI/2 + Math.PI/4; b.add(p); bx(p,0,0,.3,.22,.05,.6,'#6a3a8a'); return p; });
  const core = bx(b,0,.62,0,.18,.18,.18,'#c050f0',{glow:1});
  b.userData.set = f => { pet.forEach(p => { p.rotation.x = -1.3*(1-f); p.visible = f > .02; }); bud.visible = f < .5; core.visible = f > .3; core.scale.setScalar(.18*(.5+f)); };
  b.userData.set(0); return b;
}
SC.blocks = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:24, y0:-4, h:20, seed:91});
  const defs = {
    litter:{name:'Chorus wood and litter', cam:{t:V3(0,4,0), d:30}, build(g){ const vb = new VB(), r = rng(31);
      island(vb,0,0,0,10,(x,z,n) => n > .8 ? 'chorus_loam' : C.es,91); vb.build(g);
      bigChorus(g,-4,1,-3,9); for (let i=0;i<7;i++){ const a = r()*6.28, d = 4 + r()*5; chorusPlant(g, Math.cos(a)*d, .5, Math.sin(a)*d, .45 + r()*.3); }
      for (let i=0;i<40;i++){ const x = Math.round((r()-.5)*16), z = Math.round((r()-.5)*16); if (Math.hypot(x,z) < 8.5) { r(); blk(g,'chorus_litter',x,1,z); } }
      blk(g,'chorus_bale',4,1,2); blk(g,'chorus_bale',5,1,2);
      for (let k=0;k<3;k++) blk(g,'chorus_slab',3,1.25+k*.5,-3);
      const log = new TH.Group(); for (const [i,b] of [[-.5,'chorus_pith'],[.5,'stripped_chorus_pith']]) blk(log,b,i,0,0).rotation.z = Math.PI/2; blk(log,'chorus_planks',0,0,1); log.position.set(5,1,-1); g.add(log); },
      upd(T,L){ lab(L,0,'Large chorus tree: a Chorus Pith trunk with an amethyst core',-3.5,12,-2.5); lab(L,1,'Chorus Litter under every chorus plant',0,1.5,5); lab(L,2,'9 litter → Chorus Bale → 4 Chorus Planks or charcoal',4.5,2.4,2); lab(L,3,'Pith log, stripped log, planks: a full wood set',5,2.2,-1); }},
    bloom:{name:'Breathbloom', cam:{t:V3(0,3,0), d:34}, build(g){ const vb = new VB(), r = rng(7);
      island(vb,0,0,0,11,C.es,72); vb.build(g);
      this.b = []; for (let i=0;i<26;i++){ const a = r()*6.28, d = 1.5 + r()*9; this.b.push(bloomObj(g, Math.round(Math.cos(a)*d), .5, Math.round(Math.sin(a)*d))); }
      for (let i=0;i<5;i++){ const a = r()*6.28, d = 3 + r()*7; chorusPlant(g, Math.cos(a)*d, .5, Math.sin(a)*d, .5); }
      this.d = dragonModel(); this.d.scale.setScalar(.6); g.add(this.d);
      this.bell = blk(g,'bell',-9,1,0); blk(g,'comparator',-8,1,0,{ry:Math.PI/2}); },
      upd(T,L){ const a = T*.35, R = 13; this.d.position.set(Math.cos(a)*R, 7 + Math.sin(T*.7), Math.sin(a)*R); this.d.lookAt(Math.cos(a+.1)*R, this.d.position.y, Math.sin(a+.1)*R); this.d.userData.anim && this.d.userData.anim(T);
        let n = 0; this.b.forEach(b => { const d = Math.hypot(b.position.x - this.d.position.x, b.position.z - this.d.position.z), f = Math.max(0, Math.min(1, (11 - d)/4)); b.userData.cur = (b.userData.cur ?? 0) + (f - (b.userData.cur ?? 0))*.08; b.userData.set(b.userData.cur); if (f > .5) n++; });
        this.bell.rotation.y = n ? Math.sin(T*12)*.25 : 0;
        lab(L,0,'Blooms open and glow (light 6) as the dragon passes',this.d.position.clone().add(V3(0,3,0))); lab(L,1,n ? 'Comparator alarm: the bell rings' : 'Comparator alarm: quiet',-9,2.6,0); lab(L,2,'Feed an open bloom to a Grazer to breed it',4,2,-6); }},
    coral:{name:'Coral fans and bone meal', cam:{t:V3(3,2,0), d:30}, build(g){ const vb = new VB(), r = rng(12);
      island(vb,-3,0,0,8,C.es,13); island(vb,12,-1,0,4,C.es,14); vb.build(g);
      this.fan = []; for (let i=0;i<16;i++){ const x = Math.round(-3 + (r()-.5)*11), z = Math.round((r()-.5)*11); const c = r()>.3 ? 'domain_coral_fan' : 'domain_coral'; const f = blk(g,c,x,1,z); f.material = f.material.clone(); f.material.userData.base = f.material.color.clone(); f.rotation.y = r()*3; this.fan.push(f); }
      for (let i=0;i<6;i++){ const x = 12 + Math.round((r()-.5)*4), z = Math.round((r()-.5)*4); blk(g,'bleached_domain_coral_fan',x,0,z,{ry:x+z}); }
      this.gz = grazerModel(); this.gz.position.set(-5,2,-2); g.add(this.gz); this.cl = cloudBoxes(g, 10, 3, 4, '#d78fcf', .25, 9); this.cl.forEach(c => c.position.x -= 5);
      this.bm = itemModel('bone-meal',.06); this.bm.position.set(12,2.2,0); g.add(this.bm);
      const ring = new TH.Mesh(new TH.CylinderGeometry(9,9,8,40,1,true), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.08, side:TH.DoubleSide, depthWrite:false})); ring.position.set(-3,2,0); g.add(ring); },
      upd(T,L){ this.gz.userData.anim(T); this.gz.position.y = 2 + Math.sin(T)*.2; this.bm.rotation.y = T; this.fan.forEach((f,i) => f.material.color.copy(f.material.userData.base).multiplyScalar(.85 + Math.sin(T*2+i)*.15));
        lab(L,0,'Living fans glow (light 4); shears take them; a fan crafts Coral Dust',-3,3.2,3); lab(L,1,'A Grazer pen is a coral farm: coral grows toward its breath',-5,5.5,-2); lab(L,2,'Carried out of the domain, coral bleaches',12,1.4,2); lab(L,3,'Bleached fan or block → 3 Bone Meal',12,3.6,0); }},
    worn:{name:'Worn End Stone', cam:{t:V3(0,2,0), d:28}, build(g){ const vb = new VB();
      island(vb,0,0,0,10,(x,z,n,d) => d < 6.5 ? 'worn_end_stone' : C.es,55);
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) for (let y=1;y<=3;y++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 && !(z===2 && x===0 && y<3)) vb.add(x,y,z, y===3 && e===2 ? 'chiseled_end_stone_bricks' : 'worn_end_stone'); }
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) vb.add(x,4,z,'end_stone_bricks');
      vb.build(g); for (let i=0;i<14;i++){ const a = i*.9; bx(g,Math.cos(a)*(3+i%3),.52,Math.sin(a)*(3+i%3),1.2,.02,.08,'#c4bd8c').rotation.y = a; }
      this.d = dragonModel(); this.d.scale.setScalar(.55); g.add(this.d); this.e = endermanModel('#120e18','#c58cff'); this.e.position.set(8.5,.5,0); this.e.scale.setScalar(.45); g.add(this.e); },
      upd(T,L){ const u = (T*.18) % 1, x = -22 + u*44; this.d.position.set(x, 3.2, 0); this.d.rotation.y = Math.PI/2; this.d.userData.anim && this.d.userData.anim(T); this.e.userData.anim(T);
        lab(L,0, Math.abs(x) < 4 ? 'The dragon flies through: nothing breaks' : 'Stonecutter: end stone → Worn End Stone, 1:1',0,6.5,0); lab(L,1,'No End mob spawns on it',8.5,3.4,0); lab(L,2,'World gen lays it around the Roost perch',0,1.2,7); }},
    shelf:{name:'Shelf buds and Suspended End Stone', cam:{t:V3(0,5,0), d:34}, build(g){ const vb = new VB(), r = rng(19);
      island(vb,-9,0,0,6,C.es,44); island(vb,10,0,2,5,C.es,45);
      for (let k=1;k<=9;k++) vb.add(-9 + (k>5?1:0),k,0, k === 9 ? 'drift_crystal' : 'shelf_crystal');
      for (let i=0;i<9;i++) vb.add(-4 + i*1.6|0, 3 + Math.round(Math.sin(i*.7)), 1, 'suspended_end_stone');
      vb.build(g);
      this.bridge = g.children[g.children.length-1];
      for (let i=0;i<9;i++) bx(g,(-4 + i*1.6|0),3 + Math.round(Math.sin(i*.7))-.5,1,1.02,.05,1.02,'#8ff0ff',{glow:1,op:.6});
      this.buds = [0,1,2,3,4,5].map(i => { const b = new TH.Group(); b.position.set(-9 + (i%2?1.6:-1.6), 1 + i*1.2, (i%3)-1); blk(b,'large_shelf_crystal_bud',0,.5,0,{s:1.2}); g.add(b); return b; });
      this.field = new TH.Mesh(new TH.SphereGeometry(10,24,16), new TH.MeshBasicMaterial({color:'#8ff0ff', transparent:true, opacity:.06, depthWrite:false})); this.field.position.set(-6,4,0); g.add(this.field);
      this.v = person(); g.add(this.v); },
      upd(T,L){ this.buds.forEach((b,i) => b.scale.setScalar(.35 + ((T*.15 + i*.17) % 1)*.9)); const u = (T*.25) % 2, k = Math.min(1,u);
        const a = V3(-9,.6,-2), b = V3(10,.6,0); this.v.position.lerpVectors(a,b,k); this.v.position.y += Math.sin(k*Math.PI)*9; this.v.rotation.y = Math.PI/2; this.v.userData.walk(T, k < 1);
        lab(L,0,'Buds grow inside a Drift field (a placed one: slowly, for XP)',-9,11,0); lab(L,1,'Suspended End Stone: stays put in a field, falls outside',2,5,1); lab(L,2,'Inside a field you jump higher and land soft',this.v.position.clone().add(V3(0,2.6,0))); }},
    kelp:{name:'Tendrils, pods and mat', cam:{t:V3(0,-3,0), d:32}, build(g){ const vb = new VB(), r = rng(23);
      island(vb,0,4,0,8,C.es,61);
      this.pods = []; for (let k=0;k<16;k++){ const dx = Math.round((r()-.5)*11), dz = Math.round((r()-.5)*11); if (Math.hypot(dx,dz) > 6) continue; const len = 6 + (r()*9|0); for (let q=1;q<=len;q++) vb.add(dx, 4-3-q, dz, 'void_tendril'); if (r() > .4) this.pods.push(bx(g,dx+.4,4-3-len*.6,dz,.3,.3,.3,'#3fd0b0',{glow:1})); }
      for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x,z)<3.5) vb.add(x,5,z,'tendril_mat');
      vb.build(g);
      const sea = tearSea(80); sea.rotation.x = -Math.PI/2; sea.position.y = -16; g.add(sea);
      this.p = person(); this.p.position.set(3,-6,3); this.p.scale.setScalar(.9); g.add(this.p); this.pod = bx(this.p,.45,1.1,.3,.25,.25,.25,'#3fd0b0',{glow:1});
      this.dr = drifterModel(); g.add(this.dr); this.j = person('#c0503d'); this.j.scale.setScalar(.9); g.add(this.j); },
      upd(T,L){ const u = (T*.12) % 1; this.p.position.y = 3 - u*13; this.p.position.set(4,this.p.position.y,0); this.p.rotation.y = -Math.PI/2; this.p.userData.walk(T*.6,true);
        const a = T*.3; this.dr.position.set(Math.cos(a)*7, -14.6, Math.sin(a)*7); this.dr.lookAt(Math.cos(a+.2)*7, -14.6, Math.sin(a+.2)*7); this.dr.userData.anim(T);
        const jy = (T*.4) % 2; this.j.position.set(-5, jy < 1 ? 5.5 : 5.5 + Math.sin((jy-1)*Math.PI)*4 - (jy-1)*0, -1); this.j.rotation.y = .4;
        this.pods.forEach((p,i) => p.material.color.copy(p.material.userData.base).multiplyScalar(.8 + Math.sin(T*1.5+i)*.2));
        lab(L,0,'Void Tendrils are climbable: a way down to the Drifters',4,this.p.position.y + 2.4,0); lab(L,1,'Tendril Pods: light 4, edible, lure and breed Drifters',this.pods[0] ? this.pods[0].position.clone().add(V3(0,1,0)) : V3(0,-3,0)); lab(L,2,'Tendril Mat: cuts fall damage 80%',-5,7.5,-1); lab(L,3,'Drifters follow a held pod',this.dr.position.clone().add(V3(0,1.5,0))); }},
    pool:{name:'Tear Frogs and Tear Cubes', cam:{t:V3(0,1,0), d:24}, build(g){ const vb = new VB();
      island(vb,0,0,0,9,(x,z,n,d) => d < 4.2 ? null : C.es,81);
      const pc = []; for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++) if (Math.hypot(x,z) < 4.2) pc.push([x,-.3,z]);
      vb.build(g); tearPool(g, pc);
      this.fr = [['#7a4fd0',-6,2],['#2fa38f',5,-4],['#a8a6bc',2,6]].map(([c,x,z]) => { const f = tearFrogModel(c); f.position.set(x,.5,z); f.lookAt(0,.5,0); g.add(f); return f; });
      this.cb = [1.6,1,.5].map((sz,i) => { const c = tearCubeModel(sz); c.position.set(-2 + i*2.5,.55,-1 + i); g.add(c); return c; });
      this.lt = [['violet_void_froglight',-7.5,-1],['teal_void_froglight',6.5,-5.5],['pale_void_froglight',3.5,7.5]].map(([c,x,z]) => blk(g,c,x,1,z)); },
      upd(T,L){ this.fr.forEach((f,i) => f.userData.anim(T+i)); this.cb.forEach((c,i) => c.userData.anim(T*.9+i*1.3));
        const k = (T*.4) % 3, sm = this.cb[2], fr = this.fr[0]; const tg = fr.userData.tongue; tg.scale.z = k > 1 && k < 1.3 ? 1 + Math.sin((k-1)/.3*Math.PI)*40 : 1; tg.position.z = .7 + (tg.scale.z-1)*.05; sm.visible = !(k > 1.15 && k < 2.6);
        this.lt[0].scale.setScalar(k > 1.2 && k < 2.6 ? 1 : .001);
        lab(L,0,'Tear Frog: eats small Tear Cubes, leaves a Void Froglight',fr.position.clone().add(V3(0,1.6,0))); lab(L,1,'Tear Cube: splits; its hit can shove you sideways, never off an edge',this.cb[0].position.clone().add(V3(0,2.6,0))); lab(L,2,'Three froglights: violet, teal, pale grey',this.lt[1].position.clone().add(V3(0,1.2,0))); }}
  };
  const S = pickScene(s, defs, 'litter'); S.cam = {target:V3(0,3,0), dist:30, el:.35, az:.7, min:6, max:110};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

SC.cave = () => {
  const s = new TH.Scene(); lights(s,.55,.7); atmos(s,{R:20, y0:-14, h:24, n:90, seed:97, col:'#8f7ad8', size:2});
  const vb = new VB(), R = 15, H = 16;
  const carve = (x,y,z) => { const f1 = Math.abs(x*.9 + Math.sin(y*.35)*2.2 - 3) < 1.1 + (y < -9 ? 2 : 0), f2 = Math.abs(x + 6 + Math.sin(y*.3+1)*1.5) < .8 && y > -10, ch = Math.hypot(x-1, y+8.5, z*.7) < 3.4; return f1 || f2 || ch; };
  const geo = V3(-8,-6,-2);
  for (let x=-R;x<=R;x++) for (let z=-R;z<=0;z++) for (let y=-H;y<=0;y++){
    const d = Math.hypot(x,z), lim = R*(1 - Math.pow(-y/H, 1.6)) - hn(x,z,3)*1.5; if (d > lim) continue;
    if (carve(x,y,z) && y < -1) continue;
    const gd = Math.hypot(x-geo.x, y-geo.y, z-geo.z); if (gd < 2.2) continue;
    let c = hn(x,y*3,z) > .55 ? C.es2 : C.es, o;
    if (gd < 3.2) c = gd < 2.7 ? (hn(x,y,z) > .8 ? 'budding_amethyst' : 'amethyst_block') : 'calcite';
    else if (y === 0) c = C.es;
    else if (y < -1 && (carve(x+1,y,z)||carve(x-1,y,z)||carve(x,y+1,z)||carve(x,y-1,z))) c = 'crusted_end_stone';
    else if (Math.abs(x*.4 - y*.8 - 4) < .6 && x > 3) c = hn(x,y,z) > .7 ? 'crying_obsidian' : C.obs;
    if (z === 0 && hn(x*3,y,7) > .97 && y < -6) c = 'abyss_moss';
    vb.add(x,y,z,c,o);
  }
  const pc = []; for (let x=-2;x<=4;x++) for (let z=-3;z<=0;z++) if (Math.hypot(x-1,z+1) < 2.6) pc.push([x,-11,z]);
  vb.build(s); tearPool(s, pc);
  const fl = bx(s,-4,-9.6,-1,1,1,1,'teal_void_froglight');
  const sacs = [[4.6,-5,-1],[5.4,-8,-2],[-5.2,-4,-1]].map(([x,y,z]) => { const g = new TH.Group(); g.position.set(x,y,z); blk(g,'crawler_sac',0,0,0,{s:.9}); s.add(g); return g; });
  const cr = [0,1].map(i => { const m = seamCrawlerModel(); m.scale.setScalar(.6); m.rotation.z = i ? -Math.PI/2 : Math.PI/2; s.add(m); return m; });
  const L = [0,1,2,3,4,5].map(() => ({t:'', p:V3(), hide:false}));
  return {scene:s, cam:{target:V3(0,-7,0), dist:50, el:.08, az:0, min:10, max:100}, labels:L,
    update(T){ cr[0].position.set(4.1, -6 + Math.sin(Math.floor(T*1.5)*.7)*2.5, -1); cr[1].position.set(-6.4, -7 + Math.sin(Math.floor(T*1.2)*.9)*2, -2); cr.forEach((c,i) => c.userData.anim(T+i));
      lab(L,0,'Cracks in the island’s side lead in; the top stays vanilla',3,1.5,0); lab(L,1,'Amethyst geode, reshelled in end stone',geo.clone().add(V3(0,3.8,0))); lab(L,2,'Obsidian and Crying Obsidian veins',9,-8,0); lab(L,3,'Seam Crawlers wait on fissure walls; Crawler Sacs hatch them in the dark',cr[0].position.clone().add(V3(0,2,0))); lab(L,4,'A void-tear pool in the deepest chamber',1,-9.6,0); lab(L,5,'A froglight makes a cave safe: Crawlers avoid light 10+',-4,-8.2,-1); }};
};

SC.vaults = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-4, h:20, n:110, seed:73});
  const room = (g, cracked) => { const vb = new VB(); for (let x=-6;x<=6;x++) for (let z=-5;z<=5;z++){ vb.add(x,0,z, cracked && hn(x,z,4) > .7 ? 'crumbled_purpur' : (hn(x,z,2)>.5?C.pur:C.pur2)); if (z===-5 || Math.abs(x)===6) for (let y=1;y<=5;y++) if (!(cracked && hn(x,y,z) > .78)) vb.add(x,y,z, y%3 ? (cracked && hn(x,y,z) > .6 ? 'crumbled_purpur' : C.pur) : 'end_stone_bricks'); } vb.build(g); };
  const vaultObj = (g, x, y, z, o={}) => { const v = new TH.Group(); v.position.set(x,y,z); g.add(v); blk(v, o.cracked ? 'cracked_vault' : o.id || 'guarded_vault',0,0,0,{s:1.2}); const glow = bx(v,0,0,.62,.5,.5,.02,'#ffd27a',{glow:1,op:.5});
    const ch = [blk(v,'chain',0,0,.66,{s:1.5}), blk(v,'chain',0,0,.66,{s:1.5})]; ch[0].rotation.z = .7 + Math.PI/2; ch[1].rotation.z = .7;
    if (o.cracked){ ch.forEach(c => c.visible = false); }
    v.userData = {glow, ch}; return v; };
  const defs = {
    guarded:{name:'Guarded Vault', cam:{t:V3(0,1.5,-1), d:30, el:.75}, build(g){ room(g); this.v = vaultObj(g,0,1.1,-4); this.sh = [[-4,-2],[4,-2],[-1,3]].map(([x,z]) => { const m = shulkerModel(); m.position.set(x,.5,z); g.add(m); return m; }); this.p = person(); this.p.position.set(2,.5,4); this.p.rotation.y = Math.PI; g.add(this.p); this.loot = [itemModel('void-enchantment',.04), itemModel('diamond',.04)]; this.loot.forEach(l => g.add(l)); },
      upd(T,L){ const k = (T*.25) % 6, dead = Math.min(3, Math.floor(k)); this.sh.forEach((m,i) => { m.visible = i >= dead; m.userData.anim(T+i); }); const open = dead >= 3;
        this.v.userData.ch.forEach((c,i) => { c.position.y = open ? -.6 - (k-3)*.2 : 0; c.visible = !open || k < 3.6; }); this.v.userData.glow.visible = open; this.loot.forEach((l,i) => { l.visible = open && k > 3.6; const u = Math.min(1,(k-3.6)*.8); l.position.set(i*.6 - .3, 1.6 + Math.sin(u*Math.PI)*1.5, -3.2 + u*2.5); l.rotation.y = T*2; });
        lab(L,0, open ? 'Last guard down: the chains fall and it opens, once per player' : `Sealed: ${3-dead} guard${3-dead===1?'':'s'} left; a click only rattles the chains`,0,3.2,-4); lab(L,1,'Guards: the shulkers placed in its room',this.sh[2].position.clone().add(V3(0,2,0))); L[1].hide = dead >= 3; }},
    custodian:{name:'The Custodian (early sketch, superseded by the built model)', cam:{t:V3(0,12,0), d:24}, build(g){ const vb = new VB();
      for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) for (let y=0;y<=12;y++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===3 || y===12) vb.add(x,y,z, y%4===0 ? 'end_stone_bricks' : C.pur); }
      for (const [x,z] of [[-3,-3],[3,-3],[-3,3],[3,3]]) for (let y=13;y<=14;y++) vb.add(x,y,z,C.pur2);
      vb.build(g); this.c = custodianModel(); this.c.position.set(-.5,12.5,.5); this.c.scale.setScalar(.8); g.add(this.c); this.v = vaultObj(g,2,13.1,-2,{id:'top_vault'}); this.v.userData.glow.visible = false; },
      upd(T,L){ this.c.userData.anim(T);
        lab(L,0,'Early sketch (now built): the Custodian, a First the city set rigid; slow while watched, open when it lands from a blink',-.5,18.2,.5); lab(L,1,'Top vault: its only guard is the Custodian',2,15,-2); lab(L,2,'It walks the upper floors of each Domain City’s tallest tower (shown open here)',0,6,3.5); lab(L,3,'Killed once per city',-.5,12.8,4); }},
    decaying:{name:'Decaying city vaults', cam:{t:V3(0,1.5,-1), d:30, el:.75}, build(g){ room(g, true); this.v = vaultObj(g,0,1.1,-4,{cracked:true}); this.v.userData.glow.visible = false;
      this.a = shulkerModel({cracked:true, col:'#8a6e8a', col2:'#6a556a'}); this.a.position.set(-3,.5,-1); g.add(this.a); this.b = shelllessModel(); this.b.position.set(3,.5,1); g.add(this.b);
      for (let i=0;i<6;i++) bx(g,3 + (i%3-1)*.5,.52,1 + (i>>1)*.3 - .4,.4,.02,.06,'#5a4a5a').rotation.y = i; },
      upd(T,L){ this.a.userData.anim(T); this.b.userData.anim(T); lab(L,0,'Cracked Vault: front panel hanging open, opens by hand',0,3,-4); lab(L,1,'About half keep a cracked shell, with poor aim',-3,2.6,-1); lab(L,2,'The rest are Shellless, beside a scuffed floor',3,2.2,1); }},
    ship:{name:'Caged Brewer on the ship', cam:{t:V3(0,1.5,0), d:18}, build(g){ const vb = new VB();
      for (let x=-3;x<=3;x++) for (let z=-6;z<=6;z++){ if (Math.abs(x) <= 3 - Math.max(0, Math.abs(z)-3)*.8) vb.add(x,0,z, hn(x,z,1)>.5?C.pur:C.pur2); }
      for (let z=-5;z<=5;z+=2) { vb.add(-3,1,z,C.pur2); vb.add(3,1,z,C.pur2); } vb.build(g);
      this.b = cagedBrewer(); this.b.position.set(0,.5,0); g.add(this.b); this.x = blk(g,'brewing_stand',2,1,-3,{op:.55}); },
      upd(T,L){ this.b.userData.anim(T); lab(L,0,'The ship’s brewing stand is gone: a caged End Brewer stands in its place',0,3.3,0); lab(L,1,'Vanilla brewing stand (removed)',2,2.3,-3); }}
  };
  const S = pickScene(s, defs, 'guarded'); S.cam = {target:V3(0,2,0), dist:22, el:.35, az:.6, min:5, max:90};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

SC.roles = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:20, y0:-2, h:16, n:90, seed:31, col:'#5ff2d6'});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n,d) => n > .82 ? C.sculk : C.es,33); vb.build(s);
  const w = wellHeartModel(); w.position.set(0,.6,-4); w.scale.setScalar(1.4); s.add(w);
  const R = [
    ['Wellkeeper', -7.5, 1.15, g => { const b = bx(g,0,3.9,.9,.7,.2,.5,'#3a2a2a'); bx(g,0,4.02,.9,.5,.05,.35,'#58e2c8',{glow:1}); }],
    ['Mender', -4.5, 1, g => { for (const sx of [-1,1]) bx(g,sx*.55,1.2,0,.3,.4,.3,'#6a2fa0',{glow:1}); }],
    ['Gatherer', -1.5, .92, g => { const o = new TH.Group(), orbs = []; for (let i=0;i<8;i++) orbs.push(bx(o,0,0,0,.22,.22,.22,'#c6ff6a',{glow:1})); g.add(o); o.userData.anim = t => orbs.forEach((b,i) => b.position.set(Math.sin(t*1.4+i*.8)*.9, 1.6 + Math.cos(t*1.1+i)*.4 + i*.05, .6 + Math.cos(t*1.4+i*.8)*.5)); g.userData.extra = o; }],
    ['Wayfinder', 1.5, 1.05, g => { g.userData.out = true; }],
    ['Mourner', 4.5, 1, g => { for (const y of [3.3,3.9,4.5]) bx(g,0,y,.22,.82,.12,.02,'#05030a'); }],
    ['Elder', 7.5, 1.25, g => { const m = moteModel(); m.position.y = 3.5; m.scale.setScalar(2.2); g.add(m); g.userData.extra = m; }]
  ];
  const fs = R.map(([n,x,h,add]) => { const f = firstModel(n.toLowerCase()); f.scale.set(h*.7,h*.7,h*.7); f.position.set(x,.5,1); if (!['Wellkeeper','Mender','Mourner'].includes(n)) add(f); /* the real role models carry their own kit */ f.userData.r0 = f.userData.out ? Math.PI : 0; s.add(f); return f; });
  const L = R.map(() => ({t:'', p:V3(), hide:false}));
  return {scene:s, cam:{target:V3(0,2.5,0), dist:36, el:.22, az:0, min:6, max:60}, labels:L,
    update(T){ fs.forEach((f,i) => { f.userData.anim(T+i); if (f.userData.extra && f.userData.extra.userData.anim) f.userData.extra.userData.anim(T); }); w.userData.anim(T); R.forEach(([n,x,h],i) => lab(L,i,n,x,h*.7*4.3 + 1.1,1)); }};
};

SC.wastes = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:50, y0:-10, h:30, n:160, seed:131});
  const vb = new VB();
  island(vb,-30,0,0,7,(x,z,n) => { if (n > .93) plant(vb,-30+x,1,z,n); return C.es; },141);
  island(vb,-12,0,0,6,(x,z,n) => n > .85 ? 'worn_end_stone' : C.es,142);
  for (let x=-6;x<=6;x++) for (let z=-6;z<=6;z++){ const d = Math.hypot(x,z); if (d > 6) continue; const sh = x > 0 ? 3 : 0; const h = Math.max(1, Math.round((6-d)*.9)); for (let k=0;k<h;k++) vb.add(6+x, sh - k + (k>0 ? 0 : 0), z, k===0 ? C.es : (hn(x,k,z)>.5?C.es2:C.es)); if (d < 2 && x === 0) for (let y=1;y<=5-Math.round(d*2);y++) vb.add(6+x,sh+y,z,C.es2); }
  const tears = [];
  for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ const d = Math.hypot(x,z); if (d > 7) continue; const cr = Math.hypot(x-2,z+1) < 2.2 || Math.hypot(x+3,z-3) < 1.6; const top = Math.round(Math.max(0,(4-d))*.7); const h = Math.max(1, Math.round((7-d)*1.1)); for (let k=0;k<h;k++){ if (cr && k < 1) continue; vb.add(26+x, top - k - (cr?1:0), z, k===0 && !cr ? C.es : (hn(x,k,z)>.5?C.es2:C.es)); } if (cr) tears.push([26+x, top-1, z]); if (hn(x,z,9) > .93) for (let y=1;y<=4;y++) vb.add(26+x,top+y,z,C.es2); }
  vb.build(s); tearPool(s, tears);
  const ol = onlookerModel(); ol.position.set(26,12,6); s.add(ol);
  const hol = hollowModel(); hol.scale.setScalar(.6); s.add(hol);
  const li = lithModel(); s.add(li); const rider = person(); rider.scale.setScalar(.8); li.add(rider); rider.position.set(0,.5,0);
  const dr = [0,1].map(() => { const m = drifterModel(); m.scale.setScalar(.6); s.add(m); return m; });
  const L = [0,1,2,3,4,5].map(() => ({t:'', p:V3(), hide:false}));
  return {scene:s, cam:{target:V3(-2,0,0), dist:105, el:.28, az:0, min:12, max:200}, labels:L,
    update(T){ ol.userData.anim(T); hol.userData.anim(T); hol.position.set(22 + Math.sin(T*.15)*4, 4, 8); ol.lookAt(hol.position); ol.position.set(hol.position.x - 3, 11, hol.position.z + 5);
      const u = (Math.sin(T*.12)*.5 + .5), x = 33 + u*0; li.position.set(10 + u*10, -6, -14); li.userData.anim(T); rider.userData.walk(T,false);
      dr.forEach((m,i) => { m.position.set(li.position.x - 1 + i*2, -11, li.position.z + i); m.userData.anim(T); m.rotation.y = Math.PI/2; });
      lab(L,0,'Domain: smooth, stable space',-30,6,0); lab(L,1,'First Margin: rougher edges',-12,5,0); lab(L,2,'Wastes: sheared, stepped, spired',6,9,0); lab(L,3,'Deep Wastes: pocked, craters of void tears',26,7,-6);
      lab(L,4,'The Onlooker shadows a Hollow and keeps stray XP',ol.position.clone().add(V3(0,3.6,0))); lab(L,5,'The Lith: a living ferry; Drifters follow its shadow',li.position.clone().add(V3(0,2.6,0))); }};
};

SC.changes = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:-8, h:30, n:160, seed:57});
  const portalRing = (g, x, y, z) => { const vb = new VB(); for (let dx=-3;dx<=3;dx++) for (let dz=-3;dz<=3;dz++){ const d = Math.hypot(dx,dz); if (d < 3.6){ vb.add(x+dx,y,z+dz,'bedrock'); if (d > 2.5) vb.add(x+dx,y+1,z+dz,'bedrock'); } } for (let k=1;k<=4;k++) vb.add(x,y+k,z,'bedrock'); vb.build(g); const p = bx(g,x,y+.95,z,5,.06,5,'#05030a',{glow:1}); const st = []; const r = rng(3); for (let i=0;i<18;i++){ const a = r()*6.28, d = r()*2.3; st.push(bx(g,x+Math.cos(a)*d,y+1,z+Math.sin(a)*d,.1,.02,.1, r()>.5?'#9fe3ff':'#c9a8ff',{glow:1})); } return st; };
  const defs = {
    eyrie:{name:'The Eyrie, reworked', cam:{t:V3(0,5,0), d:66}, build(g){ const vb = new VB();
      island(vb,0,0,0,16,(x,z,n,d) => { if (n > .93 && Math.hypot(x+6,z-5) > 4 && Math.hypot(x-9,z+6) > 8) plant(vb,x,1,z,n); return C.es; },101);
      for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ const d = Math.hypot(x-6,z+4); const h = Math.round(Math.max(0, 9 - d*1.4 + hn(x,z,5)*1.5)); for (let y=1;y<=h;y++) vb.add(x+3,y,z-2, y===h && d < 2 ? 'worn_end_stone' : (hn(x,y,z)>.5?C.es2:C.es)); }
      for (let i=0;i<6;i++){ const a = i/6*6.28 + .3, px = Math.round(Math.cos(a)*12), pz = Math.round(Math.sin(a)*12), h = 7 + (i%3)*2; for (let y=1;y<=h;y++) vb.add(px,y,pz,C.obs); }
      vb.build(g); this.st = portalRing(g,-6,1,5);
      this.d = dragonModel(); this.d.scale.setScalar(.6); this.d.position.set(9,10.6,-6); g.add(this.d);
      for (const [x,y,z] of [[-30,-2,10],[-22,0,18],[-14,-1,26]]){ const v2 = new VB(); island(v2,x,y,z,2.5,C.es,x*3); v2.build(g); } },
      upd(T,L){ this.st.forEach((m,i) => m.visible = Math.sin(T*2+i*1.7) > -.3); this.d.rotation.y = -2.2 + Math.sin(T*.3)*.1; if (this.d.userData.anim) this.d.userData.anim(T*.3);
        lab(L,0,'The Roost now sits up on a hill: the Eyrie Dragon rests there',9,15,-6); lab(L,1,'A full-size End portal in the Eyrie',-6,4,5); lab(L,2,'No fight fog: the whole arena stays in view',0,14,-14); lab(L,3,'Stepping-stone islands out to the satellites',-22,3,18); }},
    city:{name:'Cities at the domain edge', cam:{t:V3(0,4,0), d:70}, build(g){ const vb = new VB();
      island(vb,0,0,0,7,C.es,111); island(vb,26,-2,4,6,C.es,112);
      const tw = (x,z,w,h) => { for (let y=1;y<=h;y++) for (let dx=-w;dx<=w;dx++) for (let dz=-w;dz<=w;dz++) if (Math.max(Math.abs(dx),Math.abs(dz))===w || y===h) vb.add(x+dx,y-2,z+dz, y%4===0 || y===h ? 'amethyst_block' : C.pur); };
      tw(25,4,2,16); tw(29,2,1,10); vb.build(g);
      const ring = new TH.Mesh(new TH.CylinderGeometry(24,24,20,64,1,true), new TH.MeshBasicMaterial({color:'#e07fc2', transparent:true, opacity:.07, side:TH.DoubleSide, depthWrite:false})); ring.position.y = 4; g.add(ring);
      const no = new TH.Group(); bx(no,0,0,0,6,.4,.4,'#ff5a5a',{glow:1}).rotation.z = .8; bx(no,0,0,0,6,.4,.4,'#ff5a5a',{glow:1}).rotation.z = -.8; no.position.set(0,10,0); g.add(no); },
      upd(T,L){ lab(L,0,'Domain cities only near the domain’s outer edge, styled in amethyst',25,17,4); lab(L,1,'Never on the Eyrie',0,14,0); lab(L,2,'Domain edge',0,15,-24); }},
    drifter:{name:'Void Drifter rework', cam:{t:V3(0,2,0), d:30}, build(g){ const vb = new VB(); island(vb,-12,2,0,5,C.es,121); vb.build(g);
      const sea = tearSea(90); sea.rotation.x = -Math.PI/2; sea.position.y = -4; g.add(sea);
      this.d = drifterModel(); this.d.scale.setScalar(2.6); g.add(this.d); this.p = person(); this.d.add(this.p); this.p.scale.setScalar(1/2.6); this.p.position.set(0,.3,.1); },
      upd(T,L){ const a = T*.25; this.d.position.set(Math.cos(a)*8, 1 + Math.sin(T*.8)*2.2, Math.sin(a)*8); this.d.lookAt(Math.cos(a+.15)*8, this.d.position.y, Math.sin(a+.15)*8); this.d.userData.anim(T);
        lab(L,0,'Bigger, ridden like a horse: rise, sprint, maybe a fling to land',this.d.position.clone().add(V3(0,4,0))); lab(L,1,'The void-tear floor gets a stranger look',0,-3,10); }},
    lattice:{name:'Leaving the Lattice', cam:{t:V3(0,3,0), d:22}, build(g){ this.p = person(); g.add(this.p); bx(g,0,-.05,0,3,.1,3,'#1c2a34',{op:.6});
      const r = rng(41); this.st = []; for (let i=0;i<70;i++){ const th = r()*6.28, ph = .35 + r()*1.0, d = 13; const c = i < 8 ? '#5ff2d6' : (i < 40 ? '#f0b648' : '#cfc4ff'); this.st.push(bx(g,Math.cos(th)*Math.sin(ph)*d, Math.cos(ph)*d*.7 + 3, Math.sin(th)*Math.sin(ph)*d, i<40?.35:.15,i<40?.35:.15,i<40?.35:.15,c,{glow:1})); }
      this.ring = new TH.Mesh(new TH.RingGeometry(.9,1.1,40,1,0,.01), new TH.MeshBasicMaterial({color:'#5ff2d6', side:TH.DoubleSide})); this.ring.rotation.x = -Math.PI/2; this.ring.position.y = .05; g.add(this.ring); },
      upd(T,L){ const u = (T*.3) % 1.3, k = Math.min(1, u/1); this.p.scale.y = u < 1 ? .82 : 1; this.ring.geometry.dispose(); this.ring.geometry = new TH.RingGeometry(.9,1.1,40,1,0,Math.max(.01,k*6.283));
        lab(L,0, u < 1 ? `Hold crouch 3 s to leave (${(k*3).toFixed(1)} s)` : 'Back out where you went in',0,2.8,0); lab(L,1,'Orange: other constellations',this.st[12].position); lab(L,2,'Teal: the way home',this.st[2].position); lab(L,3,'A 2 s hold, then 8 to 16 s of flight; no HUD',0,-1,2); }}
  };
  const S = pickScene(s, defs, 'eyrie'); S.cam = {target:V3(0,5,0), dist:52, el:.35, az:.7, min:6, max:160};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// ---------- creature models: the mod's GeckoLib files, converted to Blockbench space by scripts/book-creatures.py ----------
// Each creatures/<id>.js sets window.MOBD[id] = {tw, th, bones, els, anims}; pages name the scene 'mob:<id>'.
const mobWait = {};
function mobLoad(id, cb){
  const M = window.MOBD || (window.MOBD = {});
  if (M[id]) return cb(M[id]);
  if (mobWait[id]) return mobWait[id].push(cb);
  mobWait[id] = [cb];
  const sc = document.createElement('script'); sc.src = `creatures/${id}.js`;
  sc.onload = () => { const q = mobWait[id]; delete mobWait[id]; if (M[id]) q.forEach(f => f(M[id])); };
  sc.onerror = () => { const q = mobWait[id]; delete mobWait[id]; q.forEach(f => f(null)); };
  document.head.appendChild(sc);
}
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
// A variant id 'base@v' draws base's model with creatures/base-v.png, and shows only the wearer's optional bones:
// role_<v>_<n> on the First (none on a plain First), var_<v> on the Lith (var_grove when no variant is named).
function mobShows(n, v){
  if (n.startsWith('role_')) return !!v && n.startsWith(`role_${v}_`);
  if (n.startsWith('var_')) return n === `var_${v || 'grove'}`;
  return true;
}
// Bones a variant draws at its own rest scale, as the game's renderer does: the Young Dragon is the wild dragon's model
// with a juvenile's bigger head, shorter wings and shorter tail (YoungDragonRenderer).
const MOB_BONE_SCALE = {'wild-dragon@young':{head:1.4, wing_arm_left:.78, wing_arm_right:.78, tail_1:.85}};
function mobBuild(D, id, root){
  const [base, vr] = id.split('@');
  // one texture per skin and one geometry per cube, shared by every copy of the creature
  const rad = TH.MathUtils.degToRad, tex = skinTex(vr ? base + '-' + vr : base), GC = D.geo || (D.geo = []);
  const mat = new TH.MeshLambertMaterial({map:tex, alphaTest:.5, side:TH.DoubleSide});
  const matT = new TH.MeshLambertMaterial({map:tex, transparent:true, alphaTest:.02, depthWrite:false, side:TH.DoubleSide});
  // what the game draws at full brightness (its glowmask), as light of its own: creatures/<id>-glow.png
  const gn = [vr ? base + '-' + vr : base, base].find(n => (window.MOBGLOW || {})[n]);
  if (gn) for (const m of [mat, matT]){ m.emissive = new TH.Color('#ffffff'); m.emissiveMap = skinTex(gn + '-glow'); }
  const bones = {}, rest = {}, at = {};
  for (const b of D.bones) at[b.n] = b.o;
  for (const b of D.bones){
    const g = new TH.Group(); g.rotation.order = 'ZYX';
    const po = b.p ? at[b.p] : [0,0,0];
    g.position.set(b.o[0]-po[0], b.o[1]-po[1], b.o[2]-po[2]); g.rotation.set(rad(b.r[0]), rad(b.r[1]), rad(b.r[2]));
    const k = (MOB_BONE_SCALE[id] || {})[b.n] || 1; g.scale.setScalar(k);
    bones[b.n] = g; rest[b.n] = {p:g.position.clone(), r:g.rotation.clone(), s:g.scale.clone()};
  }
  for (const b of D.bones){ (b.p && bones[b.p] ? bones[b.p] : root).add(bones[b.n]); bones[b.n].visible = mobShows(b.n, vr); }
  D.els.forEach((e, ei) => {
    if (!GC[ei]){ const i = e.i || 0, s = [0,1,2].map(k => Math.max(e.t[k] - e.f[k] + i*2, .001));
      const geo = GC[ei] = new TH.BoxGeometry(s[0], s[1], s[2]), uv = geo.attributes.uv;
      e.u.forEach((f,n) => { if (!f){ const p = geo.attributes.position; for (let k=0;k<4;k++) p.setXYZ(n*4+k, 0, 0, 0); return; } const u1 = f[0]/D.tw, v1 = 1 - f[1]/D.th, u2 = f[2]/D.tw, v2 = 1 - f[3]/D.th;
        uv.setXY(n*4, u1, v1); uv.setXY(n*4+1, u2, v1); uv.setXY(n*4+2, u1, v2); uv.setXY(n*4+3, u2, v2); }); }
    const geo = GC[ei];
    const mesh = new TH.Mesh(geo, e.tr ? matT : mat); if (e.tr) mesh.renderOrder = 1;
    const bo = at[e.b] || [0,0,0], r = e.r || [0,0,0], piv = new TH.Group(); piv.rotation.order = 'ZYX';
    piv.position.set(e.o[0]-bo[0], e.o[1]-bo[1], e.o[2]-bo[2]); piv.rotation.set(rad(r[0]), rad(r[1]), rad(r[2]));
    mesh.position.set((e.f[0]+e.t[0])/2 - e.o[0], (e.f[1]+e.t[1])/2 - e.o[1], (e.f[2]+e.t[2])/2 - e.o[2]);
    piv.add(mesh); (bones[e.b] || root).add(piv);
  });
  return {bones, rest};
}
// The viewer plays a creature two ways: a state (from creatures/states.js) chains its clips in game order, cross-fading
// between them as GeckoLib does; a clip button drills into one clip on a loop. Clips no state names land in "Other".
const MOB_FADE = .25, MOB_MIN = 2.4;
// The First's role clips (idle_<role>_*, stretch_walk_elder) only show on that role's page, where its idles join the Idle chain.
const FIRST_ROLES = ['wellkeeper','mender','gatherer','wayfinder','mourner','elder'];
function mobStates(id, info, v){
  let all = info.anims.map(a => a[0]);
  if (id === 'the-first'){
    const mine = k => !FIRST_ROLES.some(r => r !== v && (k.startsWith(`idle_${r}_`) || k.endsWith(`_${r}`)));
    all = all.filter(mine);
    if (v && all.includes(`stretch_walk_${v}`)) all = all.filter(k => k !== 'stretch_walk');
  }
  // a variant with states of its own (the Young Dragon on the wild dragon's model) plays only the clips they name
  const own = v && (window.MOBSTATES || {})[`${id}@${v}`];
  if (own){ const mine = new Set(own.flatMap(x => x[2])); all = all.filter(k => mine.has(k)); }
  const named = (own || (window.MOBSTATES || {})[id] || []).map(([n,w,c]) => ({n, w, c:c.filter(k => all.includes(k))})).filter(x => x.c.length);
  const used = new Set(named.flatMap(x => x.c)), rest = all.filter(k => !used.has(k));
  if (rest.length) named.push({n:'Other', w:'Clips not yet sorted into a state', c:rest});
  if (id === 'the-first' && v){ const own = all.filter(k => k.startsWith(`idle_${v}_`)), idle = named.find(x => x.n === 'Idle');
    if (idle) idle.c = idle.c.concat(own.flatMap(k => ['idle', k])); }
  return named;
}
SC.mob = id => {
  const s = new TH.Scene(); lights(s, .72, .8);
  const base = id.split('@')[0], info = (window.MOBS || {})[base] || {anims:[]}, states = mobStates(base, info, id.split('@')[1]);
  const holder = new TH.Group(), root = new TH.Group(); holder.rotation.y = Math.PI; root.scale.setScalar(1/16); holder.add(root); s.add(holder);
  const L = [{t:'Loading the model…', p:V3(0,0,0)}, {hud:true, t:''}];
  let M = null, st = states[0] || null, clip = null, solo = false, step = 0, t = 0, prev = null;
  const meta = k => { const a = info.anims.find(x => x[0] === k); return a ? {len:a[1], loop:a[2]} : {len:1, loop:'loop'}; };
  // how long a clip holds its place in a chain: whole loops of at least MOB_MIN seconds, or a one-shot plus a beat
  const span = k => { const m = meta(k); return m.loop === 'loop' ? Math.ceil(MOB_MIN/m.len)*m.len : m.len + (m.loop === 'hold' ? .9 : .3); };
  const clipTime = (k, tt) => { const m = meta(k); if (m.loop === 'loop') return tt % m.len; return solo ? Math.min(tt % (m.len + 1.2), m.len) : Math.min(tt, m.len); };
  const apply = (k, tm) => {
    const a = M.D.anims.find(x => x.n === k); if (!a) return; const rad = TH.MathUtils.degToRad;
    for (const b of a.bones){
      const g = M.bones[b.n]; if (!g) continue;
      if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); g.rotation.x += rad(v[0]); g.rotation.y += rad(v[1]); g.rotation.z += rad(v[2]); }
      if (b.ch.position){ const v = mobSample(b.ch.position, tm); g.position.x += v[0]; g.position.y += v[1]; g.position.z += v[2]; }
      if (b.ch.scale){ const v = mobSample(b.ch.scale, tm), k = M.rest[b.n].s; g.scale.set(Math.max(v[0],1e-4)*k.x, Math.max(v[1],1e-4)*k.y, Math.max(v[2],1e-4)*k.z); }
    }
  };
  const reset = () => { for (const n in M.bones){ const g = M.bones[n], r = M.rest[n]; g.position.copy(r.p); g.rotation.copy(r.r); g.scale.copy(r.s); } };
  const snap = () => { const o = {}; for (const n in M.bones){ const g = M.bones[n]; o[n] = [g.position.clone(), g.rotation.x, g.rotation.y, g.rotation.z, g.scale.clone()]; } return o; };
  const pose = () => {
    if (!M) return; reset(); if (!clip) return;
    const w = prev ? Math.min(1, t/MOB_FADE) : 1;
    if (w < 1){
      apply(prev.k, prev.tm); const A = snap(); reset(); apply(clip, clipTime(clip, t));
      for (const n in M.bones){ const g = M.bones[n], a = A[n];
        g.position.lerpVectors(a[0], g.position, w); g.rotation.set(a[1] + (g.rotation.x - a[1])*w, a[2] + (g.rotation.y - a[2])*w, a[3] + (g.rotation.z - a[3])*w); g.scale.lerpVectors(a[4], g.scale, w); }
    } else { prev = null; apply(clip, clipTime(clip, t)); }
  };
  const marks = () => {
    const p = document.querySelector(`[data-pickfor="${S.id}"]`); if (!p) return;
    p.querySelectorAll('[data-act=state]').forEach(b => b.setAttribute('aria-pressed', !!st && b.dataset.k === st.n));
    const row = p.querySelector('.clips');
    if (row && row.dataset.st !== (st && st.n)){ row.dataset.st = st ? st.n : '';
      row.innerHTML = st ? [...new Set(st.c)].map(k => `<button type="button" data-act="pick" data-k="${k}">${k.replace(/_/g,' ')}</button>`).join('') : ''; }
    p.querySelectorAll('[data-act=pick]').forEach(b => { b.setAttribute('aria-pressed', solo && b.dataset.k === clip); b.classList.toggle('now', !solo && b.dataset.k === clip); });
    const w = p.querySelector('.why'); if (w) w.textContent = st ? (solo ? `One clip, on a loop: ${clip.replace(/_/g,' ')}. Pick ${st.n} again to play the chain.` : (st.w ? st.w + '. ' : '') + (st.c.length > 1 ? `Chain of ${st.c.length} clips.` : 'One clip.')) : '';
  };
  const hud = () => { L[1].t = !clip ? '' : solo ? `${clip.replace(/_/g,' ')} (one clip)` : `${st.n} · ${clip.replace(/_/g,' ')}${st.c.length > 1 ? ` (${step+1}/${st.c.length})` : ''}`; };
  const go = (k, fade, from) => { prev = fade && !RM && M && clip ? (from || {k:clip, tm:clipTime(clip, t)}) : null; clip = k; t = 0; hud(); pose(); marks(); };
  const S = {scene:s, labels:L, picks:info.anims.map(a => [a[0], a[0].replace(/_/g,' ')]), first:info.anims.length ? info.anims[0][0] : null, states,
    cam:{target:V3(0,1,0), dist:6, el:.28, az:.75, min:1, max:60},
    state(n){ const x = states.find(q => q.n === n) || states[0]; if (!x) return; const from = M && clip ? {k:clip, tm:clipTime(clip, t)} : null; st = x; solo = false; step = 0; S.key = x.n; go(x.c[0], true, from); },
    pick(k){ if (states.some(q => q.n === k)) return S.state(k); solo = true; S.key = k; if (!st || !st.c.includes(k)) st = states.find(q => q.c.includes(k)) || st; go(k, true); },
    act(a,k){ if (a === 'pick') S.pick(k); if (a === 'state') S.state(k); },
    update(T, dt){ if (!M) return; t += dt;
      if (!solo && st && !RM && t >= span(clip)){ step = (step + 1) % st.c.length; go(st.c[step], true); }
      pose(); }};
  mobLoad(base, D => {
    if (!D){ L[0].t = 'The model did not load. Reload the page to try again.'; views.forEach(v => v.dirty = true); return; }
    M = mobBuild(D, id, root); M.D = D; L[0].hide = true;
    // frame the rest pose: centre the target, distance from the model's size
    reset(); holder.updateMatrixWorld(true);
    const box = new TH.Box3(); holder.traverseVisible(o => { if (o.isMesh){ o.geometry.computeBoundingBox(); box.union(o.geometry.boundingBox.clone().applyMatrix4(o.matrixWorld)); } });
    const c = box.getCenter(V3()), sz = box.getSize(V3()), r = sz.length()*.42 + .05;
    pose();
    S.cam.target = c; S.cam.dist = r*3.9; S.cam.min = r*1.2; S.cam.max = r*9;
    for (const v of views) if (v.S === S){ v.tgt.copy(c); v.dist = S.cam.dist; v.dirty = true; }
  });
  S.mount = p => { p.dataset.pickfor = S.id; p.innerHTML = `<span class="states" aria-label="States">${states.map(x => `<button type="button" data-act="state" data-k="${x.n}">${x.n}</button>`).join('')}</span><span class="clips" aria-label="Clips in this state"></span><span class="why small"></span>`; marks(); };
  return S;
};

// ---------- renderer and views ----------
const R = new TH.WebGLRenderer({antialias:true, alpha:true});
R.shadowMap.enabled = true; R.shadowMap.type = TH.PCFSoftShadowMap; // only scenes with a shadow-casting light (the trailers) pay for it
R.setPixelRatio(1);
let RW = 0, RH = 0;
const ensure = (w,h) => { if (w > RW || h > RH){ RW = Math.max(w,RW); RH = Math.max(h,RH); R.setSize(RW,RH,false); } };
const scenes = {}, getS = id => scenes[id] || (scenes[id] = id.startsWith('mob:') ? SC.mob(id.slice(4)) : relight(SC[id]()));
let views = [];
// Light spilling off whatever glows: the frame shrunk, squared twice so only its brightest parts are left, laid back
// over itself. Plain 2D canvas, so it costs little and works on a phone.
const BL = [document.createElement('canvas'), document.createElement('canvas')];
function bloom(x, cv, w, h, amt){
  BL.forEach((b, i) => { const k = i ? 18 : 6, bw = Math.max(2, w/k|0), bh = Math.max(2, h/k|0); if (b.width !== bw || b.height !== bh){ b.width = bw; b.height = bh; }
    const c = b.getContext('2d'); c.imageSmoothingEnabled = true; c.globalCompositeOperation = 'copy'; c.drawImage(i ? BL[0] : cv, 0, 0, bw, bh);
    if (!i){ c.globalCompositeOperation = 'multiply'; for (let k=0;k<(i ? 0 : 4);k++) c.drawImage(b, 0, 0); } });
  x.save(); x.globalCompositeOperation = 'lighter'; x.imageSmoothingEnabled = true; x.imageSmoothingQuality = 'high';
  x.globalAlpha = .55*amt; x.drawImage(BL[0], 0, 0, w, h); x.globalAlpha = .7*amt; x.drawImage(BL[1], 0, 0, w, h); x.restore();
}
// The film look: the frame laid over itself in soft light (deeper shadows, richer colour), and darker towards the edges.
function grade(x, cv, w, h, amt){
  x.save(); x.globalCompositeOperation = 'soft-light'; x.globalAlpha = .3*amt; x.drawImage(cv, 0, 0);
  x.globalCompositeOperation = 'multiply'; x.globalAlpha = amt; x.fillStyle = '#ffeaf6'; x.fillRect(0, 0, w, h); // End Stone is cream, not lime: take a little green out
  const g = x.createRadialGradient(w/2, h*.48, Math.min(w,h)*.42, w/2, h/2, Math.hypot(w,h)*.56); g.addColorStop(0, 'rgba(8,4,18,0)'); g.addColorStop(1, 'rgba(8,4,18,.62)');
  x.globalCompositeOperation = 'source-over'; x.globalAlpha = amt; x.fillStyle = g; x.fillRect(0, 0, w, h); x.restore();
}
class View {
  constructor(el){
    this.el = el; this.cv = el.querySelector('canvas'); this.ctx = this.cv.getContext('2d'); this.lbx = el.querySelector('.lb');
    this.S = getS(el.dataset.scene); const c = this.S.cam || (this.S.cam = {dist:10});
    this.mode = c.mode || 'orbit'; this.az = c.az ?? .6; this.elv = c.el ?? .5; this.dist = c.dist; this.tgt = (c.target||V3()).clone();
    this.yaw = c.yaw || 0; this.pitch = c.pitch || 0;
    this.cam = new TH.PerspectiveCamera(c.fov || 42, 1, .1, 3000); this.idle = 9; this.dirty = true;
    if (this.S.picks){
      const fig = el.closest('figure'), p = fig && fig.querySelector('.pick'); this.S.id = el.dataset.scene; this.S.view = this;
      if (p && this.S.mount) this.S.mount(p);
      else if (p){ p.dataset.pickfor = this.S.id; p.innerHTML = this.S.picks.map(([k,n]) => `<button type="button" data-act="pick" data-k="${k}">${n}</button>`).join(''); }
      const keep = this.S.key; if (this.S.states) this.S.states.some(q => q.n === keep) || !keep ? this.S.state(keep) : this.S.pick(keep); else this.S.pick(keep || this.S.first);
      this.filmy = !!fig.querySelector('.vc');
    }
    if (this.S.film || this.filmy){
      this.mode = 'film'; this.fa = 0; const fig = el.closest('figure');
      this.pb = fig && fig.querySelector('[data-act=play]'); this.sk = fig && fig.querySelector('.seek'); this.tc = fig && fig.querySelector('.tc');
      this.cap = document.createElement('div'); this.cap.className = 'capt'; el.appendChild(this.cap); el.classList.add('film');
      if (this.S.title){ this.ttl = document.createElement('div'); this.ttl.className = 'ttl'; this.ttl.textContent = this.S.title; el.appendChild(this.ttl); }
      if (this.S.ft === undefined){ this.S.ft = 0; this.S.playing = !RM; }
    }
    this.lbs = (el.classList.contains('nolab') ? [] : this.S.labels).map(l => { const d = document.createElement('div'); d.className = l.hud ? 'hud' : 'lab'; d.textContent = l.t; this.lbx.appendChild(d); return [d,l]; });
    const pts = new Map(); let pd = 0;
    el.addEventListener('pointerdown', e => { if (e.target.closest('button,input')) return; el.setPointerCapture(e.pointerId); pts.set(e.pointerId, [e.clientX, e.clientY]); this.idle = 0; el.classList.add('used'); });
    el.addEventListener('pointermove', e => {
      if (!pts.has(e.pointerId)) return; const [x,y] = pts.get(e.pointerId), dx = e.clientX-x, dy = e.clientY-y; pts.set(e.pointerId,[e.clientX,e.clientY]);
      if (pts.size === 2){ const [a,b] = [...pts.values()], d = Math.hypot(a[0]-b[0], a[1]-b[1]); if (pd) this.zoom(pd/d); pd = d; }
      else if (this.mode === 'film'){ this.fa -= dx*.006; }
      else if (this.mode === 'look'){ this.yaw += dx*.005; this.pitch = Math.max(-1.4, Math.min(1.4, this.pitch + dy*.005)); }
      else { this.az -= dx*.008; this.elv = Math.max(-.3, Math.min(1.45, this.elv + dy*.008)); }
      this.idle = 0; this.dirty = true;
    });
    const up = e => { pts.delete(e.pointerId); pd = 0; };
    el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up);
    el.addEventListener('wheel', e => { if (this.mode === 'look') return; e.preventDefault(); this.zoom(Math.exp(e.deltaY*.0012)); this.idle = 0; }, {passive:false});
    if (this.S.init) this.S.init(this);
  }
  zoom(f){ const c = this.S.cam; this.dist = Math.max(c.min||2, Math.min(c.max||500, this.dist*f)); this.dirty = true; }
  render(){
    const r = {width:this.cv.clientWidth, height:this.cv.clientHeight}; if (r.width < 2 || r.height < 2) return;
    const dpr = Math.min(devicePixelRatio || 1, 2, Math.max(.75, Math.sqrt(2.6e6/(r.width*r.height)))), w = Math.round(r.width*dpr), h = Math.round(r.height*dpr);
    if (this.cv.width !== w || this.cv.height !== h){ this.cv.width = w; this.cv.height = h; }
    const cam = this.cam; cam.aspect = w/h; cam.updateProjectionMatrix();
    if (this.mode === 'look'){ cam.position.set(0,0,0); cam.rotation.set(this.pitch, this.yaw, 0, 'YXZ'); }
    else if (this.mode === 'film'){
      const F = this.S.film || {dur:1, steps:[], cam:() => ({p:V3(20,12,20), t:V3()})}, c = F.cam(this.S.ft), off = c.p.clone().sub(c.t).applyAxisAngle(V3(0,1,0), this.fa);
      cam.position.copy(c.t).add(off); cam.lookAt(c.t); if (c.roll) cam.rotateZ(c.roll);
      if (c.fov && c.fov !== cam.fov){ cam.fov = c.fov; cam.updateProjectionMatrix(); }
      if (this.ttl){ const on = this.S.ft > .5 && this.S.ft < 3.4; if (on !== this.ttlOn){ this.ttlOn = on; this.ttl.classList.toggle('on', on); } }
      let cap = ''; for (const [a,tx] of F.steps) if (this.S.ft >= a) cap = tx;
      if (this.cap.textContent !== cap) this.cap.textContent = cap;
      if (this.sk && document.activeElement !== this.sk) this.sk.value = Math.round(this.S.ft/F.dur*1000);
      if (this.tc) this.tc.textContent = `${clock(Math.min(this.S.ft,F.dur))} / ${clock(F.dur)}`;
      if (this.pb){ const l = this.S.playing ? 'Pause' : (this.S.ft >= F.dur ? 'Replay' : 'Play'); if (this.pb.textContent !== l) this.pb.textContent = l; }
    }
    else { const ce = Math.cos(this.elv); cam.position.set(this.tgt.x + this.dist*ce*Math.sin(this.az), this.tgt.y + this.dist*Math.sin(this.elv), this.tgt.z + this.dist*ce*Math.cos(this.az)); cam.lookAt(this.tgt); }
    cam.updateMatrixWorld();
    ensure(w,h); R.setViewport(0,0,w,h); R.setScissor(0,0,w,h); R.setScissorTest(true); if (!(this.S.paint && this.S.paint(R, cam, w, h))) R.render(this.S.scene, cam);
    this.ctx.clearRect(0,0,w,h); this.ctx.drawImage(R.domElement, 0, RH-h, w, h, 0, 0, w, h);
    if (this.S.bloom) bloom(this.ctx, this.cv, w, h, this.S.bloom);
    if (this.S.grade) grade(this.ctx, this.cv, w, h, this.S.grade);
    if (this.S.dark){ const k = this.S.dark(this.S.ft); if (k > .004){ this.ctx.fillStyle = `rgba(5,3,10,${k})`; this.ctx.fillRect(0,0,w,h); } }
    const v = V3();
    for (const [d,l] of this.lbs){
      if (l.hud){ d.textContent = l.t; continue; }
      if (d.textContent !== l.t) d.textContent = l.t;
      v.copy(l.p).project(cam);
      const on = !l.hide && v.z < 1 && Math.abs(v.x) < 1.05 && Math.abs(v.y) < 1.05;
      d.style.display = on ? '' : 'none';
      if (on) d.style.transform = `translate(${((v.x+1)/2*r.width).toFixed(1)}px,${((1-v.y)/2*r.height).toFixed(1)}px) translate(${l.al ? '-12px' : '-50%'},-100%)`;
    }
    this.dirty = false;
  }
}
// thumbnails for the bestiary entries
// thumb(k, f): the entry's real model, drawn once it has loaded; f(canvas) runs then (at once if it is cached)
const thumbs = {}, thumbWait = {};
function thumb(k, f){
  if (thumbs[k]){ if (f) f(thumbs[k]); return thumbs[k]; }
  if (thumbWait[k]){ if (f) thumbWait[k].push(f); return null; }
  thumbWait[k] = f ? [f] : [];
  const s = new TH.Scene(); lights(s,.85,.9);
  const m = BEASTS[k][1](); s.add(m);
  mobsReady(m, () => {
    if (m.userData.anim) m.userData.anim(1.3); m.traverse(o => { if (o !== m && o.userData.anim && o.userData.whenReady) o.userData.anim(1.3); });
    m.updateMatrixWorld(true);
    const b = objBox(m), c = b.getCenter(V3()), sz = b.getSize(V3()), rad = Math.max(sz.x, sz.y, sz.z)*.62 + .2;
    const cam = new TH.PerspectiveCamera(35,1,.1,500), d = rad/Math.tan(17.5*Math.PI/180);
    cam.position.set(c.x + d*.6, c.y + d*.32, c.z + d*.75); cam.lookAt(c);
    const draw = () => {
      const n = 192; ensure(n,n); R.setViewport(0,0,n,n); R.setScissor(0,0,n,n); R.setScissorTest(true);
      R.setClearColor(0x000000, 0); R.render(s, cam);
      const cv = thumbs[k] || document.createElement('canvas'); cv.width = cv.height = n; cv.getContext('2d').drawImage(R.domElement, 0, RH-n, n, n, 0, 0, n, n);
      return cv;
    };
    // the skin may still be decoding: draw now, and again a moment later
    thumbs[k] = draw(); const q = thumbWait[k]; delete thumbWait[k]; q.forEach(g => g(thumbs[k]));
    setTimeout(() => { draw(); q.forEach(g => g(thumbs[k])); }, 700);
  });
  return null;
}
let raf = 0, last = 0, T = 0, frame = 0;
function loop(now){
  raf = 0; if (document.hidden) return;
  const dt = Math.min(.05, (now - (last||now))/1000); last = now;
  if (!RM) T += dt;
  frame++;
  const seen = new Set();
  for (const v of views){
    v.idle += dt;
    if (!RM && v.mode === 'orbit' && v.idle > 2.5){ v.az += dt*.07*Math.min(1, (v.idle-2.5)/2); }
    if (!seen.has(v.S)){ seen.add(v.S);
      const tk = v.S.scene.userData.tick; if (tk) for (const f of tk) f(T, RM ? 0 : dt);
      if (v.S.film && v.S.playing){ const rdt = Math.min(.05, (now - (v.S.lastNow || now))/1000); v.S.ft += rdt; if (v.S.ft > v.S.film.dur + 2) v.S.ft = 0; }
      v.S.lastNow = now;
      if (v.S.film && v.S.playing) v.dirty = true;
      v.S.update && v.S.update(T, RM ? 0 : dt, v.S.labels, v); }
    if (!RM || v.dirty || v.S.dirtyAll) v.render();
  }
  if (views.length) raf = requestAnimationFrame(loop);
}
const kick = () => { if (!raf && views.length) { last = 0; raf = requestAnimationFrame(loop); } };
document.addEventListener('visibilitychange', kick);
window.WORLD = {thumb,
  views: () => views,
  mount(root=document){
    views = views.filter(v => document.contains(v.el));
    for (const el of root.querySelectorAll('.v3d')){
      if (el._v) { if (!views.includes(el._v)) views.push(el._v); continue; }
      try { el._v = new View(el); views.push(el._v); } catch(e){ console.error(e); el.classList.add('fail'); }
    }
    for (const c of root.querySelectorAll('canvas[data-thumb]')){
      if (c._d) continue; c._d = 1;
      try { thumb(c.dataset.thumb, t => { const x = c.getContext('2d'); x.imageSmoothingEnabled = true; x.clearRect(0, 0, c.width, c.height); x.drawImage(t, 0, 0, c.width, c.height); }); } catch(e){ console.error(e); }
    }
    views.forEach(v => v.dirty = true);
    kick();
  },
  act(fig, a, val){
    const v = fig.querySelector('.v3d')?._v; if (!v || !(v.S.act || v.S.film)) return;
    if ((a === 'pick' || a === 'state') && v.S.states){ v.S.act(a, val); views.forEach(x => x.dirty = true); if (RM) v.S.update && v.S.update(T + 5, 5, v.S.labels, v); kick(); return; }
    if (a === 'pick' && v.S.picks){ v.S.pick(val); if (v.S.film) v.S.playing = !RM; views.forEach(x => x.dirty = true); if (RM) v.S.update && v.S.update(T + 5, 5, v.S.labels, v); kick(); return; }
    if (v.S.film){ const F = v.S.film;
      if (a === 'play'){ if (!v.S.playing && v.S.ft >= F.dur) v.S.ft = 0; v.S.playing = !v.S.playing; }
      if (a === 'sound' && window.TRAILER) window.TRAILER.sound(v.S);
      if (a === 'seek'){ v.S.ft = +val/1000*F.dur; }
      v.dirty = true; kick(); return; }
    v.S.act(a, val); views.forEach(x => x.dirty = true); if (RM){ v.S.update && v.S.update(T + 5, 5, v.S.labels, v); }
  }
};
// The scene kit for extension files in more/: they add scenes to WK.SC (and creatures to WK.BEASTS); boot.js mounts.
window.WK = {relight, gl2:R.capabilities.isWebGL2, burstKind, isBlk, bcol, btex, bcanvas, bgeo, blk, tiledBox, pfx, TH, RM, C, rng, hn, ntex, M, BG, bx, VB, island, lights, V3, cloudBoxes, dragonModel, humanoid, firstModel, hollowModel, endermanModel, drifterModel, grazerModel, wyrmModel, keeperModel, postModel, crawlerModel, brewerModel, moteModel, shelllessModel, mitesModel, shadowModel, tearModel, wellHeartModel, coralModel, chorusPlant, vaulterModel, tearFrogModel, tearCubeModel, seamCrawlerModel, shulkerModel, custodianModel, cagedBrewer, onlookerModel, lithModel, BEASTS, itemModel, glider, SC, ss, seg, kf, person, flag, burst, showBurst, clock, skyBg, atmos, beamBetween, beamMesh, catModel, chorusTree, pickScene, lab, bigChorus, bloomObj, mobLoad, mobBuild, mobG, mobsReady, scutterModel, mothModel, shardmoleModel, ingestorModel, chainboundModel, shellwardModel, puffwispModel};
Object.assign(window.WK, {CVB, chorusGrow, pithTree, wellTop, voidWell, tearSea});
document.documentElement.classList.add('w3d');
}
