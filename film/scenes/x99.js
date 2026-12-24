// The test clip of film/ingame/films/bench.py, made again in the 3D engine: same place (film/world.py baked it as "bench"), same four shots.
{
const {scene, SET, V3, ss, seg, hero} = window.TR;
scene('x99a', {dur:14, biome:'chorus_grove', air:true,
  look:{top:'#141024', hor:'#2a6a74', low:'#0a2028', glow:'#357a84', stars:.4, neb:0, hemi:.42, hemiSky:'#9fb4e0', hemiGnd:'#5a4a60', key:1.5, keyCol:'#ffd2a0', keyAt:[9,6,-7], rim:.6, rimCol:'#b090ff', rimAt:[-8,5,9], shadow:22, far:90, fog:[24,120], ex:1.05, bloom:.1, con:.35, sat:1, gr:.004, motes:60, moteR:14, ap:.2},
  set(X){ X.R = SET.real(X, 'bench', {at:[3352.5, 62, 2028.5]}); X.P = hero(X, {}); X.P.hold('sword'); X.C = X.mob('seam-crawler', {}); },
  upd(t, X){
    const P = X.P, C = X.C, gy = (x, z) => X.R.ready ? X.R.ground(V3(x, 2.5, z)) : 0, up = K => K.map(([a, x, z]) => [a, x, gy(x, z), z]);
    if (t < 4) P.go(up([[0,-4,-6],[4,3,2]]), t); else if (t < 10) P.go(up([[4,0,0],[10,0,0]]), t, {yaw:t < 7 ? 0 : .2 - .75*ss(seg(t,8.2,8.7))}); else { P.go(up([[10,0,-1],[11.2,0,1.2],[12.2,0,.6],[13,0,1.6],[14,0,1.4]]), t, {yaw:0}); P.swing(seg(t,11,11.6)); P.swing(seg(t,12.8,13.4)); }
    const away = 1.6*ss(seg(t,11.3,11.6)) + 1.4*ss(seg(t,13.1,13.4)), z = 4 - 1.2*ss(seg(t,10,11)) + away - 1.2*ss(seg(t,11.9,12.9)); C.g.visible = t > 9.9; C.at(V3(0, gy(0, z), z), Math.PI); C.seq2([[0,'idle'],[10,'walk'],[11.3,'hurt',.45],[11.9,'walk'],[13.1,'hurt',.45],[13.6,'idle']], t, .2); C.hurt(Math.max(1 - seg(t,11.3,11.8), 0)*(t > 11.3 ? 1 : 0) + (t > 13.1 ? 1 - seg(t,13.1,13.6) : 0));
    X.eyeP = P.g.position.clone().add(V3(0,1.5,0)); X.mid = P.g.position.clone().add(V3(0,1,0)); X.hnd = P.g.position.clone().add(V3(-.36,.9,.45)); X.two = V3(0, gy(0, 2) + .9, 2.3); },
  shots:[[0,{on:X => X.mid, a:[80,4,10], b:[80,4,8], fov:40}],[4,{on:X => X.hnd, a:[-60,6,1.6], b:[-40,6,1.6], fov:40}],[7,{on:X => X.eyeP, a:[25,3,2.1], b:[25,3,1.9], fov:40}],[10,{on:X => X.two, a:[80,4,6.6], b:[80,4,6], fov:40}]]});
}
