// The grove at the Heart, for the end of scene 10. X.gr.life runs from 0 (dim, grey, nothing grows) to 1 (alive): the life
// spreads outward from the Heart as it rises, so ease it over six seconds or more. X.gr.heart is the Heart; hide it until it is set down.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp} = window.TR;
const DIM = {top:'#04080f', hor:'#1b3140', low:'#03060a', glow:'#28424c', hemiSky:'#7f9ab0', key:'#a9bccb', shaft:'#2c4650'}, LIVE = {top:'#0a2c44', hor:'#2f7a8c', low:'#07151c', glow:'#5fb4b4', hemiSky:'#a8dcf0', key:'#fff0cf', shaft:'#5fa79f'};
const TREES = [[-10,-9,16,{limbs:5,reach:6,crown:4}],[11,-12,11,{limbs:4,reach:5,crown:3}],[15,2,9,{limbs:3,crown:3}],[-15,3,10,{limbs:3,crown:3}],[1,-20,13,{limbs:4,reach:5,crown:4}],[-22,-14,9,{}],[22,-16,10,{}]], END = 30;
SETS.grove = {
  look:{...DIM, keyCol:DIM.key, stars:.7, neb:.6, hemi:.2, hemiGnd:'#4a3a66', key:.7, keyAt:[-16,26,-24], rim:.5, rimCol:'#9a86ff', rimAt:[12,7,-14], shadow:30, far:90, fog:[22,120], shLen:44, ex:1.05, bloom:.17, motes:320, moteCol:'#a8fff0', moteR:18, moteH:11, moteSize:.05, ap:.4},
  build(X){
    SET.isle(X, 30, {hill:4, flat:8, deep:15, seed:8, top:(n, m) => n > .9 ? 'ashen_moss' : n < .1 ? 'worn_end_stone' : 'end_stone'});
    // the place for the Heart: a low round of old brick
    for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const d = Math.hypot(x,z); if (d < 3.4) X.put(x, 0, z, hn(x,z,6) > .75 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); if (d < 1.5) X.put(x, 1, z, d < .5 ? 'chiseled_end_stone_bricks' : 'end_stone_brick_slab'); }
    TREES.forEach(([x,z,h,o]) => SET.parasol(X, x, z, h, {...o, seed:x*7+z*3+90}));
    // the fronds come out of the set so their colour can change
    const L = [], C = [], F = /fronds|driftvine/; for (let x=-36;x<=36;x++) for (let z=-36;z<=36;z++) for (let y=-14;y<=30;y++){ const b = X.cell(x,y,z); if (b && F.test(b)){ L.push([x,y,z,b]); X.put(x,y,z,null); } }
    const bins = []; for (const c of L){ const i = Math.min(7, Math.hypot(c[0],c[2])/4.5|0); (bins[i] = bins[i] || []).push(c); }
    const leaves = []; bins.forEach((b, i) => { const g = SET.loose(X, b), ms = []; g.children.forEach(m => { m.material = m.material.clone(); m.material.emissive = new TH.Color('#ffffff'); m.material.emissiveMap = m.material.map; m.material.emissiveIntensity = 0; ms.push(m.material); }); leaves.push({r:i*4.5+2, ms}); });
    // moss that spreads over the ground in rings, and everything that grows once it has
    const M = []; for (let x=-END;x<=END;x++) for (let z=-END;z<=END;z++){ const d = Math.hypot(x,z), y = X.floor(x,z); if (y < -2 || d < 3.4 || !/end_stone$|moss$/.test(X.cell(x,y,z) || '')) continue; if (SET.vein(x, z, 31, 2.6) > .8) { const i = d/1.6|0; (M[i] = M[i] || []).push([x, y+.012, z, 'breath_moss']); } }
    const moss = M.map((c, i) => c && {r:i*1.6, g:SET.loose(X, c)}).filter(Boolean); let mm; moss.forEach(m => m.g.children.forEach(q => { mm = mm || Object.assign(q.material.clone(), {}); q.material = mm; })); if (mm) mm.color.set('#a795b8');
    const grow = [], r = rng(17), kinds = ['breathbloom','breathbloom','breath_moss_carpet','grove_sprout','chorus_litter','spore_puff','domain_coral','domain_coral_fan']; for (let i=0;i<400 && grow.length<120;i++){ const a = r()*6.283, d = 3.6+Math.sqrt(r())*22, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d), y = X.floor(x,z); if (y < -2 || X.has(x,y+1,z) || grow.some(g => g.x === x && g.z === z)) continue; const b = kinds[r()*kinds.length|0], g = new TH.Group(); X.blk(b, 0, .5, 0, {g}); g.position.set(x, y, z); X.s.add(g); grow.push({g, x, z, d, w:r()*6, bloom:b === 'breathbloom'}); }
    const heart = new TH.Group(); X.blk('dragon_heart', 0, .5, 0, {g:heart, s:1}); heart.position.set(0, 1, 0); const hm = heart.children[0].material = heart.children[0].material.clone(); X.s.add(heart); const hl = X.lamp(V3(0,2.4,0), '#dcefff', .2, 24), lamps = [[-9,-6],[10,-8],[1,-15],[8,7],[-10,7]].map(([x,z]) => X.lamp(V3(x, 2.6, z), hn(x,z,1) > .5 ? '#a98cff' : '#6fe8dc', 0, 13));
    X.gr = {life:0, heart, hm, hl, lamps, leaves, moss, grow, key:.7};
    return {heart:[0,1,0], stand:[0,0,3.4], path:[[4,X.floor(4,20),20],[2,X.floor(2,11),11],[0,0,3.4]], trees:TREES.map(([x,z]) => [x, X.floor(x+2,z), z]), sit:[-3.4,0,1.4], land:[7,X.floor(7,4),4], cams:{low:[2.6,.7,6.4], back:[1.2,2.3,8.5], over:[-13,12,19], up:[1.5,.8,3]}};
  },
  tick(t, X){ const G = X.gr, k = cl(G.life), R = k*(END+4), beat = Math.pow(Math.max(0, Math.sin(t*2.2)), 6) + .6*Math.pow(Math.max(0, Math.sin(t*2.2-.7)), 6), on = G.heart.visible ? 1 : 0, near = r => ss(cl((R - r)/5)), L = X.look;
    for (const n of ['top','hor','low','glow','shaft']) L[n] = new TH.Color(DIM[n]).lerp(new TH.Color(LIVE[n]), ss(k)); X.key.color.set(DIM.key).lerp(new TH.Color(LIVE.key), ss(k)); X.key.intensity = lerp(.7, 1.35, ss(k));
    G.hl.intensity = 9*on*(.13 + .1*ss(k))*(1 + .5*beat); G.lamps.forEach((l, i) => { l.intensity = 9*.16*near(9+i)*(1+.12*Math.sin(t*1.3+i*2)); });
    G.hm.emissiveIntensity = .55 + .25*ss(k) + .7*beat;
    G.leaves.forEach(b => { const u = near(b.r); b.ms.forEach(m => { m.color.set('#5d6470').lerp(new TH.Color('#ffffff'), u); m.emissiveIntensity = .22*u; }); });
    G.moss.forEach(m => { m.g.visible = R > m.r+.5; }); G.grow.forEach(g => { const u = cl((R - g.d)/3.5), s = u <= 0 ? .0001 : u*(1+.35*Math.sin(u*Math.PI)); g.g.visible = u > 0; g.g.scale.setScalar(s); g.g.rotation.z = Math.sin(t*1.4+g.w)*.05; }); }
};
}
