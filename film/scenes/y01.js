// The friends side by side, to check skins, sitting, talking and looking (not in any trailer).
{
const {scene, SET, TH, V3, hn, friends, eyeOf} = window.TR;
scene('y01a', {dur:12, look:{top:'#3f7fc4', hor:'#e8c79a', low:'#7a6a50', glow:'#ffd9a0', stars:0, neb:0, hemi:.6, hemiSky:'#a8d0f4', hemiGnd:'#6a7a48', key:3, keyCol:'#ffd9a4', keyAt:[-14,12,14], rim:.5, rimCol:'#9fc4ff', rimAt:[10,8,-10], shadow:14, fog:[40,160], shaft:'#ffdca8', bloom:.08, motes:40, ap:.2},
  set(X){ for (let x=-20;x<=20;x++) for (let z=-20;z<=8;z++){ X.put(x, 0, z, 'grass_block'); X.put(x,-1,z,'dirt'); } X.F = friends(X, [[1,'b_sheep','hob'],[3,'h_half','bett'],[5,'c_same','hob'],[9.9,'t_well','bett']]); ['corrie','hob','bett','tuck','mother','wren'].forEach((n, i) => { X.F.add(n).px = -4 + i*1.6; }); X.E = eyeOf(X); },
  upd(t, X){ for (const n in X.F.C){ const P = X.F.C[n]; P.go([[0,P.px,0,0],[9,P.px,0,0]], t, {yaw:0}); if (n === 'corrie' || n === 'mother') P.sit(1); if (n === 'bett') P.reach(V3(4,3,4), 1); P.idle = V3(P.px,1.6,8); } X.E.position.set(.8,2.4,.6); X.F.upd(t); },
  shots:[[0, {eye:[[0,1.6,6.5]], at:[[0,1.1,0]], fov:40}],[2, {eye:[[-1.6,1.7,2.4]], at:[[-1.6,1.5,0]], fov:42}],[5, {eye:[[-3.4,1.2,2.2]], at:[[-3.6,.95,0]], fov:42}],[8, {eye:[[.8,1.4,2.2]], at:[[.6,1.2,0]], fov:42}]]});
// the four of them, for a picture
scene('y01b', {dur:4, look:{top:'#4f86c0', hor:'#e6cda6', low:'#7a6a50', glow:'#ffd9a0', stars:0, neb:0, hemi:.5, hemiSky:'#a8d0f4', hemiGnd:'#6a7a48', key:1.9, keyCol:'#ffd2a0', keyAt:[14,12,16], rim:.7, rimCol:'#ffe2b0', rimAt:[-12,8,-10], shadow:12, fog:[30,120], shaft:'#ffdca8', bloom:.08, motes:60, ap:.35},
  set(X){ for (let x=-30;x<=30;x++) for (let z=-40;z<=8;z++){ const h = z < -9 ? Math.round(3*Math.sin(x*.16+1)*Math.min(1, (-9-z)/12) + (-9-z)*.18) : 0; for (let y=Math.min(0,h)-1;y<=h;y++) X.put(x, y, z, y === h ? 'grass_block' : 'dirt'); if (z < 0 && hn(x,z,4) > .82) X.put(x, h+1, z, 'short_grass'); }
    for (let x=-9;x<=9;x++) X.put(x, 1, -3, 'oak_fence'); for (const [x,z,y] of [[-13,-15,1],[11,-17,1],[3,-24,3],[-22,-24,3],[20,-26,3]]){ const g = X.floor(x,z); for (let k=1;k<=5;k++) X.put(x,g+k,z,'oak_log'); for (let a=-2;a<=2;a++) for (let b=-2;b<=2;b++) for (let c=4;c<=7;c++) if (Math.hypot(a,b,(c-5)*1.1) < 2.6 && (a||b||c>5)) X.put(x+a,g+c,z+b,'oak_leaves'); }
    X.F = friends(X, []); [['corrie',-1.75,.25,.12],['hob',-.55,-.2,.05],['bett',.65,.1,-.12],['tuck',1.6,.45,-.2]].forEach(([n,x,z,a]) => { Object.assign(X.F.add(n), {px:x, pz:z, pa:a}); }); X.E = eyeOf(X); },
  upd(t, X){ const C = X.F.C; for (const n in C){ const P = C[n]; P.go([[0,P.px,0,P.pz],[9,P.px,0,P.pz]], t, {yaw:P.pa}); } X.E.position.set(-2.12,1.32,.75); X.E.rotation.y = .3; C.corrie.reach(V3(-2.15,1.25,1), 1); C.corrie.idle = X.E.position; C.hob.idle = X.E.position; C.bett.idle = V3(1.5,1.3,3.2); C.tuck.idle = V3(1.4,1.4,6); X.F.upd(t); },
  shots:[[0, {eye:[[-.1,1.25,5.3]], at:[[-.1,1.08,0]], fov:34, foc:() => V3(0,1.2,.2)}]]});
}
