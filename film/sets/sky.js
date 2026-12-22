// Scene 10, The Sky: over the cloud deck at first light, the one warm place in the film. The flight goes from z+ to z-, past
// the Roost's crags and between two cloud banks, to the Halo and its Fixed Star with the light behind it. 0 is the main crag's height.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp} = window.TR;
// an island of the sky: End Stone with obsidian bands, wind-cut rims, a lumpy keel drawn to a point
const crag = (X, cx, y, cz, R, sd, o={}) => { const e = o.long || 1; for (let x=-Math.ceil(R*e);x<=R*e;x++) for (let z=-R;z<=R;z++){ const a = Math.atan2(z, x/e), d = Math.hypot(x/e, z) + (SET.vein(Math.cos(a)*4+9, Math.sin(a)*4+9, sd, 2)-.5)*R*.35; if (d > R) continue; const u = d/R, n = SET.vein(x, z, sd+3, 3.4), rid = u > (o.flat || .5) && n > .7 ? 1 + (n > .9 ? 1 : 0) : 0, keel = Math.round((1-Math.pow(u, .7))*R*(o.deep || 1.25)*(.65+n*.6) + 2 + hn(x,z,sd)*1.6);
    for (let k=rid;k>=-keel;k--){ const rim = (k === -2 || k === -6 || k === -7 || k === -13); X.put(cx+x, y+k, cz+z, k === rid && u < .8 && SET.vein(x, z, sd+9, 2.2) > .9 ? 'breath_moss' : rim && !(k > -3 && u < .7) ? 'obsidian' : k < -3 && n < .1 ? 'void_slate' : 'end_stone'); } } };
const topOf = (X, x, z, y1=60, y0=-60) => { x = Math.round(x); z = Math.round(z); for (let y=y1;y>=y0;y--) if (X.has(x,y,z)) return y; return y0; };
SETS.sky = {
  look:{top:'#065a7c', hor:'#a9b59c', low:'#4f7086', glow:'#ffdb8e', sat:1.16, stars:.55, neb:.35, hemi:.42, hemiSky:'#c4dcea', hemiGnd:'#a08a9a', key:3, keyCol:'#ffe3ae', keyAt:[-34,27,-92], rim:.45, rimCol:'#a8b4ff', rimAt:[24,14,30], shadow:62, far:230, fog:[120,900], shaft:'#4a3f26', shLen:90, ex:.92, bloom:.13, motes:180, moteCol:'#fff0c8', moteR:26, moteH:20, moteSize:.06, moteV:1.2, ap:.12},
  build(X){
    // the main crag, with the Elder Perch and the old bones
    const M = [-24,0,-16]; crag(X, ...M, 17, 4, {long:1.25, flat:.86}); const px = M[0]-7, pz = M[2]-5, py = topOf(X, px, pz); let sx = px, sz = pz;
    for (let k=0;k<=25;k++){ const w = 3.6 - k*.075, a = k*.17; sx = px + Math.cos(a)*1.7; sz = pz + Math.sin(a)*1.7; for (let x=-6;x<=6;x++) for (let z=-6;z<=6;z++) if (Math.hypot(x,z) < w) X.put(sx+x, py+k, sz+z, (k>>2) % 3 === 1 ? 'obsidian' : 'end_stone'); }
    const nx = Math.round(sx), nz = Math.round(sz), ny = py+26; for (let k=0;k<=4;k++) for (let x=-8;x<=8;x++) for (let z=-8;z<=8;z++){ const d = Math.hypot(x,z), R = 3.4+k*1.05; if (d < R && (k < 2 || d > R-1.7) && !(k === 4 && hn(x,z,8) < .4)) X.put(nx+x, ny+k, nz+z, k < 2 && d < 3.6 ? 'breath_moss' : hn(x,k,z) > .8 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); }
    for (let i=0;i<7;i++){ const a = i*.9, g = ny+4; for (let k=0;k<4;k++) X.put(nx+Math.cos(a)*(7-k*k*.16), g+k, nz+Math.sin(a)*(7-k*k*.16), 'bone_block'); }
    for (let i=0;i<5;i++){ const x = M[0]-1+i*3, z = M[2]+8, y = topOf(X, x, z), H = 6 - Math.abs(i-2)*.8; for (const s of [-1,1]) for (let k=0;k<=9;k++){ const a = k/9*1.5; if (i % 3 === 1 && s > 0 && k > 5) continue; X.put(x, y+1+Math.sin(a)*H, z+s*Math.cos(a)*4.6, 'bone_block'); } X.put(x, y+1+H, z, 'bone_block'); for (const q of [1,2]) if (i < 4) X.put(x+q, y+1+H, z, 'bone_block'); }
    // the rest of the Roost, islets to hop, and far crags in the light
    const C = [[25,-9,-46,12,8],[-38,7,-84,12,13],[30,8,8,8,19],[-34,-16,46,10,23],[14,-20,74,7,29],[46,2,-104,13,37],[-70,-8,-40,14,41],[74,-14,-30,12,43]]; C.forEach(([x,y,z,R,s]) => crag(X, x, y, z, R, s));
    [[2,-7,-30,4],[9,-8,-37,3],[-9,-3,-34,3],[-24,2,-46,4],[-30,4,-60,4],[-33,5,-69,3],[18,-2,-20,3],[24,2,-8,3]].forEach(([x,y,z,R], i) => crag(X, x, y, z, R, 60+i, {deep:1}));
    const put = (l, b) => l.forEach(([x,z,n]) => { const y = topOf(X, x, z); if (y > -59) for (let k=1;k<=(n||1);k++) X.put(x, y+k, z, b); }); put([[-12,-24,2],[-10,-20,1],[-13,-9,3],[-36,-4,1],[28,-40,2],[21,-50,1],[-34,-78,2],[31,12,1],[2,-31,1]], 'stormglass'); put([[-18,-6],[-30,-8],[24,-44],[-38,-86]], 'breathbloom');
    [[24,-47,1.3],[31,5,1],[-40,-82,1.4],[48,-102,1.6]].forEach(([x,z,s]) => W.chorusPlant(X.s, x, topOf(X,x,z), z, s));
    for (const [x,y,z,R] of C.concat([[...M,15]])) for (let i=0;i<5;i++){ const a = i*1.4+x, qx = Math.round(x+Math.cos(a)*R*.55), qz = Math.round(z+Math.sin(a)*R*.55); let b = topOf(X, qx, qz); if (b < -59) continue; while (X.has(qx,b,qz)) b--; const n = 3+(hn(qx,qz,2)*6|0); for (let k=0;k<n;k++) X.put(qx, b-k, qz, k === n-1 ? 'driftvine' : 'driftvine_plant'); }
    // the Halo: two broken rings, stepped and drifting, round a platform and the Fixed Star
    const H = [2,12,-124]; for (const [R, w, sd, gaps] of [[21,1.6,3,[.6,2.6,4.7]],[33,2.1,5,[1.5,3.4,5.6]]]) for (let i=0;i<R*14;i++){ const a = i/(R*14)*6.283, gap = Math.min(...gaps.map(g => Math.abs(Math.atan2(Math.sin(a-g), Math.cos(a-g))))); if (gap < .2 && hn(i>>3, sd, 1) < .8) continue; const y = H[1] + Math.round(Math.sin(a*2+sd)*2.4), r = R + (hn(i>>2,sd,2)-.5)*1.2; for (let q=-w;q<=w;q++){ const x = H[0]+Math.cos(a)*(r+q), z = H[2]+Math.sin(a)*(r+q); X.put(x, y, z, hn(i>>2,q,sd) > .8 ? 'end_stone_bricks' : 'end_stone'); X.put(x, y-1, z, 'void_slate'); if (Math.abs(q) < w-.5 && hn(i>>1,q,7) > .4) X.put(x, y-2, z, 'void_slate'); } if (i % 47 === 9) X.put(H[0]+Math.cos(a)*r, y+1, H[2]+Math.sin(a)*r, 'end_rod'); }
    for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x,z) < 3.4) for (let k=0;k<(Math.hypot(x,z) < 2 ? 4 : 1);k++) X.put(H[0]+x, H[1]-k, H[2]+z, k ? 'void_slate' : 'end_stone_bricks');
    const star = new TH.Mesh(new TH.BoxGeometry(1.5,1.5,1.5), new TH.MeshBasicMaterial({color:new TH.Color('#fff2c4').multiplyScalar(7)})); star.position.set(H[0], H[1]+6, H[2]); star.castShadow = null; X.s.add(star); const sl = X.lamp(star.position, '#ffeec0', 1.3, 60);
    // cloud: a deck lit gold on its crowns, and two banks that leave a lane between them
    const K = {low:'#51628c', mid:'#c9b0b0', top:'#ffecbc'}, far = [0,10,90], deck = SET.clouds(X, {...K, seed:4, heaps:290, per:16, op:.82, from:far, place:r => { const a = r()*6.283, d = Math.sqrt(r())*390; return [Math.cos(a)*d, -62-r()*8-d*.03, -20+Math.sin(a)*d, 20+r()*12+d*.07, 9+Math.pow(r(), 3)*52]; }});
    const banks = SET.clouds(X, {...K, seed:12, heaps:26, per:22, op:.55, from:far, order:2, place:(r, i) => { const s = i%2 ? 1 : -1, z = 58 - r()*42 - (i%4 > 1 ? 122 : 0); return [s*(30+r()*24)+(i%4 > 1 ? 10 : 0), -34+r()*12, z, 10+r()*7, 30+r()*22]; }});
    X.sk = {star, sl, deck, banks, starY:H[1]+6};
    const t = (x, z) => [x, topOf(X, x, z), z];
    return {lane:[[6,-6,100],[4,2,60],[2,8,24],[6,9,-14],[0,12,-50],[4,19,-84],[2,24,-106]], cragTop:t(-14,-20), perch:[nx, ny+1, nz], bones:t(-19,-8), edge:t(-9,-22), crag2:t(25,-46), haloTop:[H[0], H[1], H[2]], star:[H[0], H[1]+6, H[2]], ringAt:a => t(H[0]+Math.cos(a)*21, H[2]+Math.sin(a)*21), cams:{start:[14,4,112], crag:[-19.5, topOf(X,-19,-14)+2.2, -13], lip:[-13.5, topOf(X,-13,-18)+1.6, -17.5], over:[34,26,40], halo:[14,24,-84]}};
  },
  tick(t, X){ const k = X.sk; k.star.rotation.set(t*.3, t*.5, 0); k.star.position.y = k.starY + Math.sin(t*.7)*.25; k.sl.intensity = 9*1.3*(1+.06*Math.sin(t*2.1)); k.deck.position.x = Math.sin(t*.05)*6; k.deck.position.z = t*.35; k.banks.position.z = t*.2; }
};
const W = window.WK;
}
