// Real terrain, baked out of a saved world by film/world.py into film/worlds/<name>/.
// SET.real(X, name, {at:[x, y, z], lamp, water, glow}) puts the world position `at` on the stage's origin, so a stage
// position is a world position less `at`. It answers {solid(p), wet(p)} for points on the stage. The game's own block
// light, saved in the terrain, shines in the colour `lamp`.
{
const {SET, TH, V3} = window.TR, W = window.WK;
SET.real = (X, name, q={}) => {
  const at = q.at, g = new TH.Group(), U = {uLamp:{value:new TH.Color(q.lamp || '#7fe6e0').multiplyScalar(q.lampK ?? 1.6)}, uT:{value:0}}, me = {g, ready:false, U}; g.position.set(-at[0], -at[1], -at[2]); X.s.add(g); X.mobs.push(me);
  const lit = m => { m.onBeforeCompile = h => { Object.assign(h.uniforms, U); h.vertexShader = 'attribute float aL; varying float vL;\n' + h.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nvL = aL;'); h.fragmentShader = 'uniform vec3 uLamp; varying float vL;\n' + h.fragmentShader.replace('#include <emissivemap_fragment>', 'totalEmissiveRadiance += diffuseColor.rgb*uLamp*pow(vL, 2.);'); }; return m; };
  let info, bin; const bit = (o, p) => { if (!info) return false; const [x0,y0,z0] = info.box, [sx,sy,sz] = info.grid, x = Math.floor(p.x+at[0]-x0), y = Math.floor(p.y+at[1]-y0), z = Math.floor(p.z+at[2]-z0); if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return false; const i = (y*sz+z)*sx+x; return !!(bin[o + (i >> 3)] >> (7 - (i & 7)) & 1); };
  me.solid = p => bit(info && info.full, p); me.wet = p => bit(info && info.wet, p);
  // the top of the highest rock under a point
  me.ground = p => { const c = p.clone(); c.y = Math.floor(c.y + at[1]) - at[1] + .5; for (let i=0;i<200;i++){ if (me.solid(c)) return Math.floor(c.y + at[1]) - at[1] + 1; c.y--; } return p.y; };
  // the surface of the lake over a point under water, on the stage
  me.surface = p => { const c = p.clone(); while (me.wet(c)) c.y++; return Math.floor(c.y + at[1]) - at[1] - .115; };
  (async () => {
    const dir = `../film/worlds/${name}/`, [i, b, im] = await Promise.all([fetch(dir+'world.json').then(r => r.json()), fetch(dir+'world.bin').then(r => r.arrayBuffer()), new Promise((ok, no) => { const m = new Image(); m.onload = () => ok(m); m.onerror = () => no(new Error('no texture sheet')); m.src = dir+'world.png'; })]);
    const tx = new TH.Texture(im); tx.magFilter = TH.NearestFilter; tx.minFilter = TH.LinearMipmapLinearFilter; tx.encoding = TH.sRGBEncoding; tx.anisotropy = 1; /* more would smear the pixels up close: the renderer then ignores NearestFilter */ tx.needsUpdate = true;
    const wt = W.btex('v:water_still', true), wc = q.water || '#1c7f98', mats = {solid:lit(new TH.MeshLambertMaterial({map:tx, vertexColors:true})), cut:lit(new TH.MeshLambertMaterial({map:tx, vertexColors:true, alphaTest:.4, side:TH.DoubleSide})),
      glass:lit(new TH.MeshLambertMaterial({map:tx, vertexColors:true, transparent:true, depthWrite:false, side:TH.DoubleSide})),
      water:new TH.MeshLambertMaterial({map:wt, color:wc, emissive:new TH.Color(wc), emissiveMap:wt, emissiveIntensity:q.glow ?? .16, transparent:true, opacity:q.op ?? .8, side:TH.DoubleSide, roughness:.45, depthWrite:false})}; me.mats = mats;
    const [x0,y0,z0] = i.box; for (const t of i.tiles){ const n = t.n, G = new TH.BufferGeometry(), ix = new Uint32Array(n/4*6); for (let f=0;f<n/4;f++) ix.set([f*4, f*4+1, f*4+2, f*4, f*4+2, f*4+3], f*6);
      G.setAttribute('position', i.fmt === 'u16' ? new TH.BufferAttribute(Float32Array.from(new Uint16Array(b, t.pos, n*3), v => v/256), 3) : new TH.BufferAttribute(new Float32Array(b, t.pos, n*3), 3)); G.setAttribute('uv', new TH.BufferAttribute(new Float32Array(b, t.uv, n*2), 2));
      G.setAttribute('normal', new TH.InterleavedBufferAttribute(new TH.InterleavedBuffer(new Int8Array(b, t.nor, n*4), 4), 3, 0, true)); const c = new TH.InterleavedBuffer(new Uint8Array(b, t.col, n*4), 4); G.setAttribute('color', new TH.InterleavedBufferAttribute(c, 3, 0, true)); G.setAttribute('aL', new TH.InterleavedBufferAttribute(c, 1, 3, true)); G.setIndex(new TH.BufferAttribute(ix, 1));
      const m = new TH.Mesh(G, mats[t.g]); m.position.set(x0, y0, z0); if (t.g === 'water'){ m.castShadow = null; m.receiveShadow = true; m.renderOrder = 2; } else if (t.g === 'glass'){ m.receiveShadow = true; m.renderOrder = 1; } else { m.castShadow = true; m.receiveShadow = t.g === 'cut' ? null : true; /* upright plants would stripe themselves */ } g.add(m); }
    g.updateMatrixWorld(true); info = i; bin = new Uint8Array(b); me.info = i; me.ready = true;
  })().catch(e => console.error('real terrain: ' + e.stack));
  return me;
};
}
