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
  m.userData.base = p.color.clone(); m.userData.pool = true;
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
function texOf(cv, rep, cut){
  const t = new TH.CanvasTexture(cv); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false;
  // solid blocks get the game's own mipmaps, so ground far off doesn't crawl; cut-out ones keep their edges
  if (!(cv.userData && cv.userData.cut) && !cut){ t.minFilter = TH.NearestMipmapLinearFilter; t.generateMipmaps = true; }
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
  m.userData.base = m.color.clone(); m.userData.pool = true; // shared by every scene on the page
  if (REG) REG.push(m);
  return m;
}
const BGEO = {}, BATL = {};
// a block's textures side by side in one canvas (tinted faces get their own tinted copy), so the block is one material. Each has
// its own edge pixels repeated round it, or the smaller copies for far off and smoothed edges would mix in the picture next to it
const RIM = 8;
function batlas(name){
  if (BATL[name]) return BATL[name];
  const B = window.BLK.blocks[name], tiles = [], at = {};
  for (const e of B.e) for (const d in e.fc){ const f = e.fc[d], k = f.t + (f.tint && B.tint ? '|' + B.tint : ''); if (!(k in at)){ at[k] = tiles.length; tiles.push([f.t, f.tint && B.tint ? '#' + B.tint : '']); } }
  let W = 0, H = 0, cut = false, soft = false; const pos = [];
  for (const [t] of tiles){ const cv = bcanvas(t); pos.push(W + RIM); W += cv.width + RIM*2; H = Math.max(H, cv.height + RIM*2); cut = cut || cv.userData.cut; soft = soft || cv.userData.soft; }
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const x = cv.getContext('2d'); x.imageSmoothingEnabled = false;
  tiles.forEach(([t, tint], i) => {
    const src = bcanvas(t); x.drawImage(src, pos[i], RIM);
    if (tint){ x.save(); x.beginPath(); x.rect(pos[i], RIM, src.width, src.height); x.clip(); x.globalCompositeOperation = 'multiply'; x.fillStyle = tint; x.fillRect(pos[i], RIM, src.width, src.height); x.globalCompositeOperation = 'destination-in'; x.drawImage(src, pos[i], RIM); x.restore(); }
    const l = pos[i], w = src.width, h = src.height, W2 = w + RIM*2; x.drawImage(cv, l, RIM, 1, h, l - RIM, RIM, RIM, h); x.drawImage(cv, l + w - 1, RIM, 1, h, l + w, RIM, RIM, h); x.drawImage(cv, l - RIM, RIM, W2, 1, l - RIM, 0, W2, RIM); x.drawImage(cv, l - RIM, RIM + h - 1, W2, 1, l - RIM, RIM + h, W2, RIM);
  });
  return BATL[name] = {cv, at, pos, W, H, cut, soft, tiles, tex: texOf(cv, 0, cut || soft)};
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
        uv.push((A.pos[ti] + (t[0]+eu)/16*tw)/A.W, 1 - (RIM + (t[1]+ev)/16*th)/A.H); }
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
    TBM[mk] = bmat(texOf(src, 1, cv.userData.cut || cv.userData.soft), cv.userData.cut, cv.userData.soft, !!B.glow, o); }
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
  s.add(new TH.AmbientLight('#cfd6ff', a*.38), new TH.HemisphereLight('#a9c6f0', '#5a4a34', a*.36));
  const l = new TH.DirectionalLight('#fff3e0', d*.76); l.position.set(6,12,8); s.add(l); s.userData.key = l;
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
// Their spine is in no clip (anim/motion/SerpentMotion): give it a swimmer's wave. n links, w blocks a wave, sway degrees, v turns a second
const swims = (g, n, w, sway, v) => { const U = g.userData, play = U.play, T = Math.PI*2; let at = 0; U.play = (c, t) => { at = t; play(c, t); };
  U.after = M => { let s0 = 0, v0 = 0; for (let i=0;i<=n;i++){ const b = M.bones[i < n ? 'body_'+(i+1) : 'tail_tip'], k = (i+.5)*.3125/w, a = sway*.7*(.25 + .95*Math.sqrt(i/n)), s = a*Math.sin(T*(at*v-k)), d = a*.3*Math.sin(T*(at*v*.6-k*.8)); if (b){ b.rotation.y -= (s-s0)/57.3; b.rotation.x += (d-v0)/57.3; } s0 = s; v0 = d; } }; return g; };
const wyrmModel = (o={}) => (o.whiskers || (o.n || 10) > 12) ? swims(mobG('elder-wyrm', {clip:'swim', seat:V3(0,1.3,0)}), 20, 5.6, 24, .7) : swims(mobG('wyrm', {clip:'swim', seat:V3(0,1.1,0)}), 14, 4.5, 28, .9);
const shadowModel = () => mobG('wyrm-shadow', {clip:'glide'});
const shelllessModel = () => mobG('shellless-shulker', {clip:'idle'});
// The dragons: the Eyrie (cluster) dragon by default; the old wild colours give a Ragwing, the pale ones an Eyas.
function dragonModel(o={}){
  const k = String(o.K || '').toLowerCase();
  const id = k === '#7d705f' ? 'wild-dragon' : k === '#b9b2a4' ? 'young-dragon' : 'cluster-dragon';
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
// A Dimensional Tear: three tear blocks standing a block above the ground (none spawn since 2026-12-25), with portal motes.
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
  g.userData.parts = parts; g.userData.skin = skin;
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
  shellless:['Shellless Shulker', shelllessModel], dragon:['Eyrie Sovereign', () => mobG('cluster-dragon', {clip:'perch_idle', s:2/3})],
  wild:['Ragwing', () => { const g = mobG('wild-dragon', {clip:'perch_idle'}); g.scale.setScalar(.6); return g; }],
  young:['Eyas', () => { const g = mobG('young-dragon', {clip:'perch_idle'}); g.scale.setScalar(.25); return g; }], keeper:['Threshold Keeper', keeperModel], shellward:['Shellward', shellwardModel], chainbound:['Chainbound Crawler', chainboundModel],
  scutter:['Scutter', scutterModel], moth:['Chorus Moth', mothModel], shardmole:['Shardmole', shardmoleModel],
  post:['Chain Post', postModel], tear:['Dimensional Tear', tearModel], wellheart:['Well Heart', wellHeartModel], coral:['Coral and Chorus', coralModel],
  tearfrog:['Tear Frog', () => tearFrogModel()], tearcube:['Tear Cube', () => tearCubeModel(1)], crawlerseam:['Seam Crawler', seamCrawlerModel], vaulter:['Vaulter', vaulterModel], puffwisp:['Puffwisp', puffwispModel], custodian:['The Custodian', custodianModel], onlooker:['The Onlooker', onlookerModel], lith:['The Lith', () => lithModel()], cagedbrewer:['Caged End Brewer', cagedBrewer], ingestor:['The Ingestor', ingestorModel]
};
// an item with a real model (items3d.js: our 3D item pack), its 16-pixel cube centred on the origin; s: the size of a pixel, as for itemModel
const SIDES = [[[1,1,0],[0,1,0],[0,0,0],[1,0,0]], [[0,1,1],[1,1,1],[1,0,1],[0,0,1]], [[0,1,0],[0,1,1],[0,0,1],[0,0,0]], [[1,1,1],[1,1,0],[1,0,0],[1,0,1]], [[0,1,0],[1,1,0],[1,1,1],[0,1,1]], [[0,0,1],[1,0,1],[1,0,0],[0,0,0]]], itemGeo = {}, itemTex = {};
const has3d = n => !!(window.ITEMS3D && window.ITEMS3D.items[n]);
function item3d(name, s=.12){
  const g = new TH.Group(), geos = itemGeo[name] = itemGeo[name] || (() => { const by = {};
    for (const [from, to, faces, r] of window.ITEMS3D.items[name][0]){ const R = r && new TH.Matrix4().makeRotationAxis(V3(+(r[1] === 'x'), +(r[1] === 'y'), +(r[1] === 'z')), r[2]*Math.PI/180), o = r && V3(...r[0]), k = r && r[3] ? 1/Math.cos(Math.abs(r[2])*Math.PI/180) : 1;
      for (const f in faces){ const [tx, [u0,v0,u1,v1], turn] = faces[f], b = by[tx] = by[tx] || {p:[], u:[], i:[]}, at = b.p.length/3, U = [[u0,v0],[u1,v0],[u1,v1],[u0,v1]];
        SIDES[f].forEach((c, i) => { const v = V3(...c.map((q, j) => q ? to[j] : from[j])); if (r){ v.sub(o); if (k !== 1) for (const a of 'xyz') if (a !== r[1]) v[a] *= k; v.applyMatrix4(R).add(o); } b.p.push(v.x-8, v.y-8, v.z-8); const q = U[(i+4-(turn||0)/90)%4]; b.u.push(q[0]/16, 1-q[1]/16); }); b.i.push(at, at+2, at+1, at, at+3, at+2); } }
    return Object.entries(by).map(([tx, b]) => { const G = new TH.BufferGeometry(); G.setAttribute('position', new TH.Float32BufferAttribute(b.p, 3)); G.setAttribute('uv', new TH.Float32BufferAttribute(b.u, 2)); G.setIndex(b.i); const N = G.toNonIndexed(); N.computeVertexNormals(); return [tx, N]; }); })();
  for (const [tx, G] of geos){ const t = itemTex[tx] = itemTex[tx] || (() => { const im = new Image(), t = new TH.Texture(im); im.onload = () => { t.needsUpdate = true; }; im.src = window.ITEMS3D.tex[tx]; t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return t; })();
    const m = new TH.Mesh(G, new TH.MeshLambertMaterial({map:t, alphaTest:.1, side:TH.DoubleSide})); m.scale.setScalar(s); g.add(m); }
  return g;
}
function itemModel(name, s=.12){
  if (has3d(name)) return item3d(name, s);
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
// The viewer plays a creature two ways: a state chains its clips in game order, cross-fading
// between them as GeckoLib does; a clip button drills into one clip on a loop. Clips no state names land in "Other".
const MOB_FADE = .25, MOB_MIN = 2.4;

// ---------- renderer and views ----------
const R = new TH.WebGLRenderer({antialias:true, alpha:true});
R.shadowMap.enabled = true; R.shadowMap.type = TH.PCFSoftShadowMap; // only scenes with a shadow-casting light (the trailers) pay for it
R.setPixelRatio(1);
let RW = 0, RH = 0;
const ensure = (w,h) => { if (w > RW || h > RH){ RW = Math.max(w,RW); RH = Math.max(h,RH); R.setSize(RW,RH,false); } };
const scenes = {}, getS = id => scenes[id] || (scenes[id] = relight(SC[id]()));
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
    if (this.mode === 'film'){ this.woke = performance.now(); for (const n of ['pointerdown', 'pointermove', 'focusin', 'input']) el.addEventListener(n, () => { this.woke = performance.now(); el.classList.remove('quiet'); }); } // a film's buttons step aside while it plays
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
      const q = this.S.playing && performance.now() - this.woke > 3500; if (q !== this.quiet || q !== this.el.classList.contains('quiet')) this.el.classList.toggle('quiet', this.quiet = q);
      if (this.pb){ const l = this.S.playing ? 'Pause' : (this.S.ft >= F.dur ? 'Replay' : 'Play'); if (this.pb.textContent !== l) this.pb.textContent = l; }
    }
    else { const ce = Math.cos(this.elv); cam.position.set(this.tgt.x + this.dist*ce*Math.sin(this.az), this.tgt.y + this.dist*Math.sin(this.elv), this.tgt.z + this.dist*ce*Math.cos(this.az)); cam.lookAt(this.tgt); }
    cam.updateMatrixWorld();
    ensure(w,h); R.setViewport(0,0,w,h); R.setScissor(0,0,w,h); R.setScissorTest(true); if (!(this.S.paint && this.S.paint(R, cam, w, h))) R.render(this.S.scene, cam); // a trailer may draw itself through its own lens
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
      if (!SC[el.dataset.scene] && !window.BOOKALL){ el.classList.add('wait'); continue; } // boot.js is still fetching it, and mounts again
      el.classList.remove('wait');
      const need = !scenes[el.dataset.scene] && window.WK.NEED[el.dataset.scene], wait = need && need(); // a film in a real place waits for that place
      if (wait){ el.classList.add('wait'); wait.then(() => { el.classList.remove('wait'); if (document.contains(el)) window.WORLD.mount(el.parentNode); }, e => { console.error(e); el.classList.add('fail'); }); continue; }
      // a film may lean on a script that boot.js has not fetched yet: then it waits for the next mount
      try { el._v = new View(el); views.push(el._v); el.classList.remove('fail'); } catch(e){ if (window.BOOKALL){ console.error(e); el.classList.add('fail'); } else el.classList.add('wait'); }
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
window.WK = {NEED:{}, relight, gl2:R.capabilities.isWebGL2, side3:R.capabilities.isWebGL2 ? R.getContext().getParameter(R.getContext().MAX_3D_TEXTURE_SIZE) : 0, burstKind, isBlk, bcol, btex, bcanvas, bgeo, blk, tiledBox, pfx, TH, RM, C, rng, hn, ntex, M, BG, bx, VB, island, lights, V3, cloudBoxes, dragonModel, humanoid, firstModel, hollowModel, endermanModel, drifterModel, grazerModel, wyrmModel, keeperModel, postModel, crawlerModel, brewerModel, moteModel, shelllessModel, mitesModel, shadowModel, tearModel, wellHeartModel, coralModel, chorusPlant, vaulterModel, tearFrogModel, tearCubeModel, seamCrawlerModel, shulkerModel, custodianModel, cagedBrewer, onlookerModel, lithModel, BEASTS, itemModel, glider, SC, ss, seg, kf, person, flag, burst, showBurst, clock, skyBg, atmos, beamBetween, beamMesh, catModel, chorusTree, pickScene, lab, bigChorus, bloomObj, mobLoad, mobBuild, mobG, mobsReady, scutterModel, mothModel, shardmoleModel, ingestorModel, chainboundModel, shellwardModel, puffwispModel};
Object.assign(window.WK, {CVB, chorusGrow, pithTree, wellTop, voidWell, tearSea});
document.documentElement.classList.add('w3d');
}
