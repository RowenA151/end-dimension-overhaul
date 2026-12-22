// The great empty frame in an Ancient City, far down in the Overworld's Deep Dark: the game's own city centre, block for block.
// You walk in along +x with the frame ahead; the First's small frame stands lit beside the way. X.st.lit is the small frame
// (starts lit); X.an.wake 0..1 stirs the sculk. Needs kit.js, blocks.js, structures.js and satellite.js (for the frame).
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp} = window.TR, Z = 20, DY = -7; // the frame's middle is z 0 here, its floor y 0
SETS.ancient = {
  look:{top:'#010305', hor:'#04090d', low:'#010203', glow:'#0a2a34', hemi:.2, hemiSky:'#6f9cc0', hemiGnd:'#1c3038', key:1.0, keyCol:'#9cc4e8', keyAt:[-16,34,-10], rim:.35, rimCol:'#4fb0c8', rimAt:[16,14,6], shadow:30, far:90, fog:[14,80], stars:0, neb:0, shaft:'#1c4452', shLen:26, ex:1.25, bloom:.17, motes:200, moteR:12, moteH:8, moteCol:'#7fe0ea', moteK:1, moteSize:.035, ap:.5},
  build(X){
    const st = X.st = {lit:1, fire:1, torches:[]}, put = (x, y, z, b) => X.put(x, y, z, b), way = (x, z) => Math.abs(z) < 2.6 && x < 5;
    // the floor of the cavern: sculk over deepslate, a paved way laid with wool so no step is heard
    for (let x=-34;x<=30;x++) for (let z=-32;z<=32;z++){ if (Math.hypot((x+4)*.9, z) > 32) continue; const n = SET.vein(x, z, 41, 3), r = hn(x, z, 6); put(x, -1, z, 'deepslate'); put(x, 0, z, way(x, z) ? (Math.abs(z) < 1.5 ? (r > .14 ? 'gray_wool' : 'cobbled_deepslate') : 'deepslate_tiles') : n > .42 ? 'sculk' : r > .5 ? 'cobbled_deepslate' : 'deepslate'); }
    SET.tpl(X, 'city_center_1', 0, DY, -Z, {keep:(a, b, c) => b >= 7});
    // ruins either side of the way, half eaten
    SET.tpl(X, 'large_ruin_1', -20, 1, 8, {}); SET.tpl(X, 'tall_ruin_1', -13, 1, -28, {}); SET.tpl(X, 'medium_pillar_1', -14, 1, -9, {}); SET.tpl(X, 'medium_pillar_1', -4, 1, 11, {}); SET.tpl(X, 'medium_pillar_1', -24, 1, -10, {});
    // sculk creeping up over everything, veins at its edge
    for (let x=-32;x<=17;x++) for (let z=-26;z<=26;z++){ const n = SET.vein(x, z, 43, 2.6); if (way(x, z)) continue; let y = 24; while (y > -1 && !X.has(x, y, z)) y--; if (y < 0 || /reinforced|plant|stairs|slab|carpet|pane|wall|lantern/.test(X.cell(x, y, z))) continue; if (n > .58) put(x, y, z, 'sculk'); else if (n > .5 && !X.has(x, y+1, z)) put(x, y+1, z, 'sculk_vein'); }
    for (const [x, z, b] of [[-11,5,'sculk_sensor'],[-6,-5,'sculk_sensor'],[-16,-5,'sculk_shrieker'],[1,8,'sculk_shrieker'],[-9,7,'sculk_catalyst'],[-20,4,'sculk_sensor']]) if (!X.has(x, 1, z)) put(x, 1, z, b);
    // the cavern's roof and far wall, only just there
    for (let x=-34;x<=30;x++) for (let z=-32;z<=32;z++){ const d = Math.hypot((x+4)*.9, z), y = Math.round(30 - (d/32)**3*20 + SET.vein(x, z, 47, 5)*4); if (d < 32.5) for (let k=0;k<4;k++) put(x, y+k, z, SET.vein(x, z, 45, 3) > .6 ? 'sculk' : 'deepslate'); }
    // soul lanterns on posts along the way, few of them
    const lan = [[-15,-3.4],[-7,3.4],[2,-3.4]].map(([x, z]) => { const c = Math.round(z); put(x, 1, c, 'deepslate_brick_wall'); put(x, 2, c, 'soul_lantern'); return X.lamp(V3(x, 2.1, c), '#7cc8ff', .34, 12); });
    // the First's own frame, small, lit, on a step of End Stone brick
    for (let x=-3;x<=2;x++) for (let z=6;z<=11;z++) put(x, 0, z, (x === -3 || x === 2 || z === 6 || z === 11) ? 'end_stone_bricks' : 'void_slate_tiles'); SET.frame(X, 0, -1, 8, st, -1); st.eye.visible = true; st.power = .34; st.light.color.set('#a9c4ff'); for (const [x, z] of [[-2,7],[1,7],[-2,10],[1,10]]) put(x, 1, z, 'end_stone_bricks');
    // a breath of light on the great frame so its shape reads
    const face = [V3(4.5, 13, -6), V3(4.5, 13, 6)].map(p => X.lamp(p, '#a4c4e6', .55, 20)), back = X.lamp(V3(17, 14, 0), '#4fa4d0', .7, 20);
    const SK = window.WK.bgeo('sculk').mat; SK.emissive = new TH.Color('#ffffff'); SK.emissiveMap = SK.map; SK.emissiveIntensity = .5; X.an = {wake:0, lan, face, back, sculk:SK};
    return {walk:[[-20,0,0],[-4,0,0]], threes:[[-20,0,0],[-22,0,-1.3],[-22.4,0,1.4]], stop:[[-4,0,0],[-5.6,0,-1.4],[-5.8,0,1.5]], frame:[13,10,0], sill:[13,11,0], small:st.c.toArray(), atSmall:[-.5,0,5.2,0], steps:[[4,0,0],[5,1,0],[6,2,0]],
      cams:{behind:[-27,2.3,.4], low:[-12,.8,-2], inside:[14.4,12.4,.4], small:[-6,2.4,12.4], side:[-10,3.2,-5.5]}};
  },
  tick(t, X){ const A = X.an, w = A.wake; SET.frameTick(t, X, X.st); A.lan.forEach((l, i) => { l.intensity = 9*.34*(1 + .08*Math.sin(t*2.1+i*2) + .04*Math.sin(t*7+i)); }); A.sculk.emissiveIntensity = .5 + .12*Math.sin(t*.8) + 1.6*w*(.7+.3*Math.sin(t*5)); A.face.forEach(l => { l.intensity = 9*.55*(1+.5*w); }); A.back.intensity = 9*.7*(1 + .2*Math.sin(t*.6) + 1.4*w); }
};
}
